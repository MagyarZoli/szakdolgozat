package hu.thesis.cg.builder.osa;

import hu.thesis.cg.core.api.AbstractCallGraphBuilder;
import hu.thesis.cg.core.api.BuildException;
import hu.thesis.cg.core.api.BuildRequest;
import hu.thesis.cg.core.api.InputKind;
import hu.thesis.cg.core.api.Scope;
import hu.thesis.cg.core.api.Strategy;
import hu.thesis.cg.core.model.CallEdge;
import hu.thesis.cg.core.model.CallGraph;
import hu.thesis.cg.core.model.CallKind;
import hu.thesis.cg.core.model.MethodFlag;
import hu.thesis.cg.core.model.MethodNode;
import hu.thesis.cg.core.model.NodeFactory;
import hu.thesis.cg.core.signature.MethodSignature;
import hu.thesis.cg.core.signature.SignatureStyle;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * OpenStaticAnalyzer alapú builder: forráskódból, deklarált típus szerinti (névalapú) feloldással.
 *
 * <p>CLI-azonosító: {@code osa}. Bemenet: {@link InputKind#SOURCE}.
 * Stratégia: {@link Strategy#DECLARED_TYPE}.</p>
 *
 * <h2>Lépések</h2>
 * <ol>
 *   <li>Az OSA futtatása a munkakönyvtárba ({@link OsaRunner}), vagy egy korábbi futás
 *       újrahasznosítása, ha {@code osa.reuseResults=true} és már van {@code -Method.csv}.
 *       Az OSA nagy projekten órákig futhat, ezért fontos, hogy ne kelljen megismételni.</li>
 *   <li>A metódusok beolvasása a {@code -Method.csv}-ből ({@link OsaMethodCsvReader}).
 *       Az OSA {@code LongName} oszlopa pontosan a {@link SignatureStyle#JVM} alak, ezért abból
 *       közvetlenül {@link MethodSignature} készül.</li>
 *   <li>Az élek beolvasása a beállított {@link OsaCallSource}-ból.</li>
 * </ol>
 *
 * <p>Az OSA nem adja meg a hívás fajtáját, ezért minden él {@link CallKind#UNKNOWN}.
 * A metódusok módosítóit (statikus, absztrakt) sem olvassuk ki egyelőre, így ezek a jelzők
 * hiányoznak; a névből eldönthető jelzőket a {@link NodeFactory} beállítja.</p>
 */
public final class OsaCallGraphBuilder extends AbstractCallGraphBuilder {

    /** Napló a figyelmeztetésekhez (újrahasznosított eredmény, értelmezhetetlen sorok, 0 él). */
    private static final Logger LOG = Logger.getLogger(OsaCallGraphBuilder.class.getName());

    /** Paraméter nélküli konstruktor a {@link java.util.ServiceLoader} számára. */
    public OsaCallGraphBuilder() {
    }

    @Override
    public String id() {
        return "osa";
    }

    @Override
    public String description() {
        return "OpenStaticAnalyzer, forráskód alapú elemzés (deklarált típus szerinti feloldás)";
    }

    /**
     * {@inheritDoc}
     *
     * @return mindig {@code external}: a verzió a külső programból nem olvasható ki megbízhatóan
     */
    @Override
    public String toolVersion() {
        return "external";
    }

    /**
     * {@inheritDoc}
     *
     * @return csak {@link Strategy#DECLARED_TYPE}; az OSA-ban a stratégia nem választható
     */
    @Override
    public Set<Strategy> supportedStrategies() {
        return EnumSet.of(Strategy.DECLARED_TYPE);
    }

    /**
     * {@inheritDoc}
     *
     * @return csak {@link InputKind#SOURCE}
     */
    @Override
    public Set<InputKind> supportedInputs() {
        return EnumSet.of(InputKind.SOURCE);
    }

    /**
     * Az OSA futtatása (vagy eredményének újrahasznosítása), a csúcsok és az élek beolvasása.
     *
     * <p>Az értelmezhetetlen {@code LongName}-ű metódusokat kihagyja és megszámolja (az első ötöt
     * a naplóba is kiírja), mert ezek a novemberi párosítási elemzésnél külön kategóriát jelentenek.
     * A könyvtári hívottak {@link Scope#WITH_LIBRARY} esetén {@link MethodFlag#LIBRARY} jelzős
     * csúcsként kerülnek be, fájl- és sorinformáció nélkül.</p>
     *
     * @param request a futás paraméterei; a {@code workDir} az OSA kimeneti könyvtára
     * @param graph   az üres gráf, ezt tölti fel
     * @throws BuildException ha az OSA nem indítható, hibával áll le, túllépi az időkorlátot,
     *                        vagy nem készít {@code -Method.csv}-t
     * @throws Exception      a fájlok olvasásának hibái (a {@link #build} csomagolja)
     */
    @Override
    protected void populate(BuildRequest request, CallGraph graph) throws Exception {
        Path workDir = request.workDir();
        boolean reuse = Boolean.parseBoolean(request.settings().get("osa.reuseResults").orElse("false"));

        Path methodCsv = reuse ? OsaMethodCsvReader.findMethodCsv(workDir).orElse(null) : null;
        if (methodCsv == null) {
            OsaRunner.from(request).run(workDir);
            methodCsv = OsaMethodCsvReader.findMethodCsv(workDir).orElseThrow(() -> new BuildException(
                    "Az OSA lefutott, de nem található *-Method.csv itt: " + workDir));
        } else {
            LOG.info("Korábbi OSA-eredmény újrahasznosítva: " + methodCsv);
        }

        NodeFactory factory = nodeFactory(request);
        // LongName → csúcs; az OSA LongName a JVM-stílusú azonosító, ebből készül a kért stílus
        Map<String, MethodNode> byLongName = new HashMap<>();
        int unparsable = 0;
        for (OsaMethod m : new OsaMethodCsvReader().read(methodCsv)) {
            MethodSignature sig;
            try {
                sig = SignatureStyle.JVM.parse(m.longName());
            } catch (IllegalArgumentException e) {
                // Nem várt LongName-alak: kihagyjuk, de számoljuk (a novemberi párosításnál kategorizálandó)
                if (unparsable++ < 5) {
                    LOG.warning("Nem értelmezhető LongName: " + m.longName() + " (" + e.getMessage() + ")");
                }
                continue;
            }
            byLongName.put(m.longName(), graph.addNode(factory.create(sig, fileName(m.path()), m.line(),
                    EnumSet.noneOf(MethodFlag.class))));
        }
        if (unparsable > 0) {
            LOG.warning("OSA: " + unparsable + " metódus LongName-je nem értelmezhető, kihagyva");
        }

        OsaCallSource calls = OsaCallSource.from(request.settings());
        var raw = calls.read(workDir);
        if (raw.isEmpty()) {
            LOG.warning("OSA: 0 él. Élforrás: " + calls.describe());
        }
        for (OsaCallSource.RawCall c : raw) {
            MethodNode src = byLongName.get(c.callerLongName());
            if (src == null) {
                continue; // a hívó nem az alkalmazás része
            }
            MethodNode tgt = byLongName.get(c.calleeLongName());
            if (tgt == null) {
                if (request.scope() == Scope.APPLICATION_ONLY) {
                    continue;
                }
                MethodSignature sig = SignatureStyle.JVM.parse(c.calleeLongName());
                tgt = graph.addNode(factory.create(sig, null, -1, EnumSet.of(MethodFlag.LIBRARY)));
                byLongName.put(c.calleeLongName(), tgt);
            }
            graph.addEdge(new CallEdge(src.id(), tgt.id(), CallKind.UNKNOWN, c.line()));
        }
    }

    /**
     * A fájlnév kivágása egy (Windows- vagy Unix-) útvonalból.
     *
     * @param path a teljes útvonal, vagy {@code null}
     * @return például {@code /x/p/App.java} → {@code App.java}; {@code null}, ha a bemenet {@code null}
     */
    private static String fileName(String path) {
        if (path == null) {
            return null;
        }
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return path.substring(slash + 1);
    }
}
