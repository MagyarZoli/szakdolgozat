package hu.thesis.cg.cli;

import hu.thesis.cg.core.api.BuilderRegistry;
import hu.thesis.cg.core.api.InputKind;
import hu.thesis.cg.core.api.Scope;
import hu.thesis.cg.core.api.Strategy;
import hu.thesis.cg.core.io.CsvGraphFormat;
import hu.thesis.cg.core.model.CallGraph;
import hu.thesis.cg.core.model.GraphMetadata;
import hu.thesis.cg.core.model.NodeFactory;
import hu.thesis.cg.core.signature.MethodSignature;
import hu.thesis.cg.core.signature.SignatureStyle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A parancssori felület tesztjei: a builderek felderítése és a kapcsolók ellenőrzése.
 * A tényleges gráfépítést nem futtatják (az a builder-modulok tesztjeinek dolga).
 */
class CgCliTest {

    /**
     * Mindkét builder megtalálható a {@code ServiceLoader}-rel. Ha ez elbukik, valamelyik modul
     * {@code META-INF/services} fájlja hiányzik vagy hibás, illetve a fat jarban nem fésülődtek
     * össze a services fájlok.
     */
    @Test
    void bothBuildersAreDiscovered() {
        BuilderRegistry registry = BuilderRegistry.discover();
        assertTrue(registry.find("soot").isPresent(), "soot builder");
        assertTrue(registry.find("osa").isPresent(), "osa builder");
    }

    /** A {@code cg tools} sikeresen lefut (van legalább egy builder). */
    @Test
    void toolsCommandSucceeds() {
        assertEquals(0, CgCli.newCommandLine().execute("tools"));
    }

    /** Minden alparancsnak saját súgója van ({@code cg build --help}), és az 0-val tér vissza. */
    @Test
    void subcommandHelpWorks() {
        for (String cmd : new String[]{"tools", "build", "stats", "match", "compare"}) {
            assertEquals(0, CgCli.newCommandLine().execute(cmd, "--help"), cmd);
        }
    }

    /** A {@code --bytecode} és a {@code --source} egyszerre nem adható meg (picocli: 2-es kód). */
    @Test
    void bytecodeAndSourceAreMutuallyExclusive() {
        assertEquals(2, CgCli.newCommandLine().execute("build", "-t", "soot", "--bytecode", "a.jar", "--source", "src"));
    }

    /**
     * {@code cg match} végig: egy kiírt gráf és egy kétsoros adathalmaz (egy párosítható és egy
     * hiányzó metódus) → 50%-os arány a {@code match-summary.json}-ban; a {@code --filter} kiszűri a
     * harmadik, más projekthez tartozó sort.
     *
     * @param dir ideiglenes könyvtár (JUnit adja)
     * @throws Exception fájlkezelési hiba
     */
    @Test
    void matchCommandEndToEnd(@TempDir Path dir) throws Exception {
        CallGraph g = new CallGraph(new GraphMetadata("soot", "4.7.1", Strategy.CHA, InputKind.BYTECODE, "/x.jar",
                Scope.WITH_LIBRARY, SignatureStyle.JVM, "demo", "1", Instant.parse("2026-11-27T12:00:00Z"), 1));
        g.addNode(new NodeFactory(SignatureStyle.JVM).create(
                new MethodSignature("p.A", "run", List.of("int"), "void"), "A.java", 3, Set.of()));
        Path graphDir = dir.resolve("graph");
        new CsvGraphFormat().write(g, graphDir);

        Path csv = dir.resolve("ds.csv");
        Files.writeString(csv, """
                "Project","LongName","Path","Line","bug"
                "demo","p.A.run(I)V","src/p/A.java","2","1"
                "demo","p.B.gone()V","src/p/B.java","9","0"
                "other","p.A.run(I)V","src/p/A.java","2","0"
                """);

        assertEquals(0, CgCli.newCommandLine().execute("match", graphDir.toString(), "--dataset", csv.toString(),
                "--filter", "Project=demo"));
        String summary = Files.readString(graphDir.resolve("match/match-summary.json"));
        assertTrue(summary.contains("\"queries\": 2"), summary);
        assertTrue(summary.contains("\"matchRate\": 0.5"), summary);
        assertTrue(summary.contains("\"reason.CLASS_NOT_IN_GRAPH\": 1"), summary);
    }

    /**
     * Rossz bemenetfajta: az OSA csak forrást fogad. A builder ellenőrzése még a fájl
     * létezésének vizsgálata előtt elutasítja (1-es kód, érthető hibaüzenettel).
     */
    @Test
    void wrongInputKindIsRejected() {
        assertEquals(1, CgCli.newCommandLine().execute("build", "-t", "osa", "--bytecode", "a.jar"));
    }
}
