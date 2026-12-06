package hu.thesis.cg.builder.soot;

import hu.thesis.cg.core.api.AbstractCallGraphBuilder;
import hu.thesis.cg.core.api.BuildRequest;
import hu.thesis.cg.core.api.InputKind;
import hu.thesis.cg.core.api.Strategy;
import hu.thesis.cg.core.model.CallGraph;
import soot.G;
import soot.PackManager;
import soot.Scene;
import soot.options.Options;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Soot alapú builder: bájtkódból (jar vagy class-könyvtár) épít CHA szerinti hívási gráfot.
 *
 * <p>CLI-azonosító: {@code soot}. Bemenet: {@link InputKind#BYTECODE}.
 * Stratégia: {@link Strategy#CHA}.</p>
 *
 * <h2>Fontosabb Soot-beállítások és okuk</h2>
 * <table>
 *   <caption>Soot-beállítások</caption>
 *   <tr><th>Beállítás</th><th>Miért</th></tr>
 *   <tr><td>{@code whole_program}</td><td>a hívásigráf-építés csak teljes program módban fut</td></tr>
 *   <tr><td>{@code allow_phantom_refs}</td><td>hiányzó függőségnél ne álljon le; a hiányzó
 *       osztályok „phantom” jelzőt kapnak</td></tr>
 *   <tr><td>{@code keep_line_number}</td><td>sorinformáció a csúcsokhoz és a hívási helyekhez</td></tr>
 *   <tr><td>{@code prepend_classpath}</td><td>a futtató JDK osztályai is feloldhatók</td></tr>
 *   <tr><td>{@code no_bodies_for_excluded}</td><td>a JDK metódustörzseit nem tölti be (gyorsabb,
 *       kevesebb memória); a JDK-n belüli hívásokat úgysem követjük</td></tr>
 *   <tr><td>{@code cg: all-reachable:true}</td><td>minden alkalmazásmetódus belépési pont; könyvtár
 *       jellegű kódnál nincs egyetlen {@code main}, és a hibaadathalmaz minden metódusa kell</td></tr>
 *   <tr><td>{@code cg.cha: enabled}, {@code cg.spark: disabled}</td><td>CHA algoritmus a pointer-analízis
 *       (Spark) helyett</td></tr>
 * </table>
 *
 * <p><b>Szálbiztonság:</b> a Soot globális állapota miatt a {@link #populate} {@code synchronized};
 * egy JVM-ben egyszerre egy Soot-elemzés futhat. Párhuzamos futtatáshoz külön JVM-folyamatok kellenek.</p>
 */
public final class SootCallGraphBuilder extends AbstractCallGraphBuilder {

    /** Paraméter nélküli konstruktor a {@link java.util.ServiceLoader} számára. */
    public SootCallGraphBuilder() {
    }

    @Override
    public String id() {
        return "soot";
    }

    @Override
    public String description() {
        return "Soot, bájtkód alapú elemzés (Class Hierarchy Analysis)";
    }

    /**
     * {@inheritDoc}
     *
     * <p>A Soot jarjában a Maven által elhelyezett {@code pom.properties}-ből olvassa ki.</p>
     *
     * @return például {@code 4.7.1}, vagy {@code unknown}, ha a fájl nem található (például IDE-ből,
     *         nem jarból futtatva)
     */
    @Override
    public String toolVersion() {
        try (InputStream in = G.class.getResourceAsStream("/META-INF/maven/org.soot-oss/soot/pom.properties")) {
            if (in != null) {
                Properties p = new Properties();
                p.load(in);
                return p.getProperty("version", "unknown");
            }
        } catch (IOException ignored) {
            // nem kritikus, csak a metaadatba kerül
        }
        return "unknown";
    }

    /**
     * {@inheritDoc}
     *
     * @return csak {@link Strategy#CHA}. A Soot tud RTA-t és pointer-analízist (Spark) is,
     *         ezek később itt vehetők fel a {@code configureSoot} bővítésével
     */
    @Override
    public Set<Strategy> supportedStrategies() {
        return EnumSet.of(Strategy.CHA);
    }

    /**
     * {@inheritDoc}
     *
     * @return csak {@link InputKind#BYTECODE}
     */
    @Override
    public Set<InputKind> supportedInputs() {
        return EnumSet.of(InputKind.BYTECODE);
    }

    /**
     * A Soot beállítása, az osztályok betöltése, a hívási gráf felépítése és átalakítása.
     *
     * <p>A végén {@code G.reset()} szabadítja fel a Soot memóriáját, hogy egymás után több
     * projekt is elemezhető legyen ugyanabban a JVM-ben.</p>
     *
     * @param request a futás paraméterei (bemenet, classpath, hatókör, azonosítóstílus)
     * @param graph   az üres gráf, ezt tölti fel
     */
    @Override
    protected synchronized void populate(BuildRequest request, CallGraph graph) {
        configureSoot(request);
        Scene.v().loadNecessaryClasses();
        // A "cg" csomag a beállított algoritmussal (cg.cha) felépíti a Scene hívási gráfját
        PackManager.v().getPack("cg").apply();
        new SootGraphConverter(nodeFactory(request), request.scope()).convert(Scene.v().getCallGraph(), graph);
        G.reset(); // memória felszabadítása a következő futás előtt
    }

    /**
     * A Soot globális beállításainak elvégzése a kérés alapján (lásd az osztály leírásának táblázatát).
     *
     * @param request a futás paraméterei; a {@code input} lesz a {@code process_dir}, a
     *                {@code classpath} a {@code soot_classpath}
     */
    private static void configureSoot(BuildRequest request) {
        G.reset();
        Options o = Options.v();
        o.set_whole_program(true);
        o.set_allow_phantom_refs(true);      // hiányzó függőség esetén ne álljon le
        o.set_keep_line_number(true);        // sorinformáció a csúcsokhoz és a hívási helyekhez
        o.set_prepend_classpath(true);       // a futtató JDK osztályai is elérhetők
        o.set_no_bodies_for_excluded(true);  // a JDK metódustörzseit nem tölti be (gyorsabb)
        o.set_src_prec(Options.src_prec_only_class);
        o.set_output_format(Options.output_format_none);
        o.set_process_dir(List.of(request.input().toAbsolutePath().toString()));
        if (!request.classpath().isEmpty()) {
            o.set_soot_classpath(request.classpath().stream()
                    .map(Path::toAbsolutePath).map(Path::toString)
                    .collect(Collectors.joining(File.pathSeparator)));
        }

        // Hívási gráf: CHA, belépési pont az alkalmazás minden metódusa
        // (könyvtárszerű kódnál nincs egyetlen main, így minden metódus elérhetőnek számít)
        o.setPhaseOption("cg", "all-reachable:true");
        o.setPhaseOption("cg.cha", "enabled:true");
        o.setPhaseOption("cg.spark", "enabled:false");
    }
}
