package hu.thesis.cg.builder.soot;

import hu.thesis.cg.core.api.Scope;
import hu.thesis.cg.core.model.CallEdge;
import hu.thesis.cg.core.model.CallGraph;
import hu.thesis.cg.core.model.CallKind;
import hu.thesis.cg.core.model.MethodFlag;
import hu.thesis.cg.core.model.MethodNode;
import hu.thesis.cg.core.model.NodeFactory;
import hu.thesis.cg.core.signature.MethodSignature;
import soot.Kind;
import soot.Modifier;
import soot.Scene;
import soot.SootClass;
import soot.SootMethod;
import soot.Type;
import soot.Unit;
import soot.jimple.toolkits.callgraph.Edge;
import soot.tagkit.SourceFileTag;
import soot.tagkit.Tag;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * A Soot saját hívásigráf-modelljének átalakítása az egységes {@link CallGraph}-ba.
 *
 * <p>Külön osztályban van, hogy a Soot beállítása ({@link SootCallGraphBuilder}) és az átalakítás
 * egymástól függetlenül változhasson.</p>
 *
 * <h2>Szabályok</h2>
 * <ul>
 *   <li>Az alkalmazás <b>minden</b> metódusa csúcs lesz, akkor is, ha nincs éle (izolált csúcs).
 *       A hibaadathalmazhoz párosításnál ezek is kellenek.</li>
 *   <li>Csak az alkalmazásból <b>induló</b> élek kerülnek be; a könyvtárak belső hívásait
 *       (például JDK → JDK) nem követjük. Emiatt az anonim {@code Comparator.compare} hívását a
 *       {@code List.sort} belsejéből nem látjuk.</li>
 *   <li>{@link Scope#APPLICATION_ONLY} esetén a könyvtárba mutató élek is kimaradnak.</li>
 *   <li>A Soot típusneveinek {@code toString()}-je már Java-forrás alakú
 *       ({@code java.lang.String[]}), ezért közvetlenül {@link MethodSignature}-be kerülhetnek.</li>
 * </ul>
 *
 * <p>Egy példány egy átalakításra való (a csúcsgyorsítótár miatt).</p>
 */
final class SootGraphConverter {

    /** Csúcsgyár a kért azonosítóstílussal. */
    private final NodeFactory factory;
    /** A gráf hatóköre. */
    private final Scope scope;
    /** Soot-metódus → már létrehozott csúcs, hogy minden metódusból egyszer készüljön csúcs. */
    private final Map<SootMethod, MethodNode> cache = new HashMap<>();

    /**
     * Átalakító létrehozása.
     *
     * @param factory a csúcsok létrehozásához használt gyár
     * @param scope   a gráf hatóköre
     */
    SootGraphConverter(NodeFactory factory, Scope scope) {
        this.factory = factory;
        this.scope = scope;
    }

    /**
     * Az átalakítás: először az alkalmazás összes metódusa csúcsként, majd az élek.
     *
     * @param sootGraph a Soot által épített hívási gráf ({@code Scene.v().getCallGraph()})
     * @param graph     az egységes gráf, ezt tölti fel
     */
    void convert(soot.jimple.toolkits.callgraph.CallGraph sootGraph, CallGraph graph) {
        // 1) Az alkalmazás minden metódusa csúcs, akkor is, ha nincs éle (izolált csúcsok is számítanak).
        //    Másolaton iterálunk, mert a Soot lustán bővítheti a listákat.
        for (SootClass cls : new ArrayList<>(Scene.v().getApplicationClasses())) {
            for (SootMethod m : new ArrayList<>(cls.getMethods())) {
                graph.addNode(toNode(m));
            }
        }

        // 2) Élek: csak az alkalmazásból induló hívások; a könyvtáron belüli hívásokat nem követjük
        for (Edge e : sootGraph) {
            SootMethod src = e.src();
            SootMethod tgt = e.tgt();
            if (src == null || tgt == null || !isApplication(src)) {
                continue;
            }
            if (scope == Scope.APPLICATION_ONLY && !isApplication(tgt)) {
                continue;
            }
            MethodNode s = graph.addNode(toNode(src));
            MethodNode t = graph.addNode(toNode(tgt));
            graph.addEdge(new CallEdge(s.id(), t.id(), mapKind(e.kind()), lineOf(e.srcUnit())));
        }
    }

    /**
     * Csúcs egy Soot-metódushoz, gyorsítótárral.
     *
     * @param m a Soot-metódus
     * @return a hozzá tartozó (szükség esetén most létrehozott) csúcs
     */
    private MethodNode toNode(SootMethod m) {
        return cache.computeIfAbsent(m, this::createNode);
    }

    /**
     * Új csúcs létrehozása egy Soot-metódusból: leírás, eszköztől kapott jelzők, forrásfájl, sor.
     *
     * @param m a Soot-metódus
     * @return az új csúcs
     */
    private MethodNode createNode(SootMethod m) {
        SootClass cls = m.getDeclaringClass();
        MethodSignature sig = new MethodSignature(cls.getName(), m.getName(),
                m.getParameterTypes().stream().map(Type::toString).toList(), m.getReturnType().toString());

        Set<MethodFlag> flags = EnumSet.noneOf(MethodFlag.class);
        if (m.isStatic()) {
            flags.add(MethodFlag.STATIC);
        }
        if (m.isAbstract()) {
            flags.add(MethodFlag.ABSTRACT);
        }
        if ((m.getModifiers() & Modifier.SYNTHETIC) != 0) {
            flags.add(MethodFlag.SYNTHETIC);
        }
        if (!isApplication(m)) {
            flags.add(MethodFlag.LIBRARY);
        }
        if (m.isPhantom() || cls.isPhantom()) {
            flags.add(MethodFlag.PHANTOM);
        }
        return factory.create(sig, sourceFileOf(cls), firstLineOf(m), flags);
    }

    /**
     * Az alkalmazás része-e a metódus.
     *
     * @param m a Soot-metódus
     * @return {@code true}, ha a deklaráló osztálya a bemenetből ({@code process_dir}) származik
     */
    private static boolean isApplication(SootMethod m) {
        return m.getDeclaringClass().isApplicationClass();
    }

    /**
     * A forrásfájl neve a class-fájl {@code SourceFile} attribútumából.
     *
     * @param cls a Soot-osztály
     * @return például {@code Main.java}, vagy {@code null}, ha a bájtkód nem tartalmazza
     *         (például {@code -g:none} fordítás, könyvtári osztály)
     */
    private static String sourceFileOf(SootClass cls) {
        Tag tag = cls.getTag(SourceFileTag.NAME);
        return tag instanceof SourceFileTag sft ? sft.getSourceFile() : null;
    }

    /**
     * A metódus első sora: a törzs utasításainak legkisebb sorszáma.
     *
     * <p>A bájtkód nem tárolja a deklaráció sorát, ezért ez általában a fejléc utáni első
     * utasítás sora; a forrás alapú eszközök (OSA) ettől eltérhetnek. Párosításnál ezért a sor
     * csak segédinformáció.</p>
     *
     * @param m a Soot-metódus
     * @return a sor, vagy {@code -1}, ha nincs betöltött törzs (absztrakt, natív, könyvtári metódus)
     *         vagy nincs sorinformáció
     */
    private static int firstLineOf(SootMethod m) {
        if (!m.hasActiveBody()) {
            return -1;
        }
        int min = Integer.MAX_VALUE;
        for (Unit u : m.getActiveBody().getUnits()) {
            int line = u.getJavaSourceStartLineNumber();
            if (line > 0 && line < min) {
                min = line;
            }
        }
        return min == Integer.MAX_VALUE ? -1 : min;
    }

    /**
     * A hívási utasítás sora.
     *
     * @param u a hívást tartalmazó Jimple-utasítás, vagy {@code null} implicit élnél (például {@code <clinit>})
     * @return a sor, vagy {@code -1}, ha nem ismert
     */
    private static int lineOf(Unit u) {
        return u == null ? -1 : u.getJavaSourceStartLineNumber();
    }

    /**
     * A Soot élfajtájának leképezése az egységes {@link CallKind}-ra.
     *
     * @param k a Soot élfajtája
     * @return a megfelelő {@link CallKind}; a Soot implicit élei (szál, finalize, reflexió,
     *         privileged stb.) {@link CallKind#OTHER} lesznek
     */
    private static CallKind mapKind(Kind k) {
        if (k == Kind.STATIC) {
            return CallKind.STATIC;
        } else if (k == Kind.VIRTUAL) {
            return CallKind.VIRTUAL;
        } else if (k == Kind.INTERFACE) {
            return CallKind.INTERFACE;
        } else if (k == Kind.SPECIAL) {
            return CallKind.SPECIAL;
        } else if (k == Kind.CLINIT) {
            return CallKind.STATIC_INIT;
        }
        return CallKind.OTHER; // szál, finalize, reflexió, privileged stb. implicit élek
    }
}
