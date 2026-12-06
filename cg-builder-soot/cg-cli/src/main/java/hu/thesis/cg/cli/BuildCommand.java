package hu.thesis.cg.cli;

import hu.thesis.cg.core.api.BuildException;
import hu.thesis.cg.core.api.BuildRequest;
import hu.thesis.cg.core.api.CallGraphBuilder;
import hu.thesis.cg.core.api.Scope;
import hu.thesis.cg.core.api.Strategy;
import hu.thesis.cg.core.io.CsvGraphFormat;
import hu.thesis.cg.core.model.CallGraph;
import hu.thesis.cg.core.signature.SignatureStyle;
import hu.thesis.cg.core.stats.GraphStatistics;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;

/**
 * {@code cg build}: egy hívási gráf előállítása a választott eszközzel és stratégiával,
 * az egységes CSV-formátumba.
 *
 * <h2>Menete</h2>
 * <ol>
 *   <li>a builder kiválasztása a {@code --tool} alapján;</li>
 *   <li>a stratégia eldöntése ({@code --strategy}, vagy az eszköz egyetlen stratégiája);</li>
 *   <li>a {@link BuildRequest} összeállítása a kapcsolókból és a {@code config/} beállításaiból;</li>
 *   <li>a gráf felépítése, kiírása, és a statisztikák kiírása a konzolra.</li>
 * </ol>
 *
 * <p>Alapértelmezett kimeneti könyvtár:
 * {@code results/graphs/<projekt>/<verzió>/<eszköz>-<stratégia>/}, pl.
 * {@code results/graphs/sample/1/soot-cha/}. Így ugyanannak a projektverziónak a különböző
 * stratégiájú gráfjai egymás mellé kerülnek.</p>
 */
@Command(name = "build",
        mixinStandardHelpOptions = true,
        description = "Hívási gráf előállítása egységes formátumba (nodes.csv, edges.csv, meta.json).",
        footer = {"",
                "Példák:",
                "  cg build -t soot --bytecode app.jar --cp lib/a.jar:lib/b.jar \\",
                "           -p proj --project-version 1.0",
                "  cg build -t osa --source proj/src -p proj --project-version 1.0 \\",
                "           --scope APPLICATION_ONLY"})
final class BuildCommand implements Callable<Integer> {

    /** A gyökérparancs (beállítások, builder-nyilvántartás). */
    @ParentCommand
    CgCli parent;

    /** A builder azonosítója, például {@code soot}. */
    @Option(names = {"-t", "--tool"}, required = true, paramLabel = "ESZKÖZ",
            description = "A gráfépítő azonosítója (a lista: cg tools).")
    String tool;

    /** A stratégia; {@code null}, ha nincs megadva (ilyenkor az eszköz egyetlen stratégiája). */
    @Option(names = {"-s", "--strategy"}, paramLabel = "STRATÉGIA",
            description = "Gráfépítési stratégia: ${COMPLETION-CANDIDATES}. Elhagyható, ha az eszköz csak egyet ismer.")
    Strategy strategy;

    /** A bemenet: pontosan az egyik kapcsoló kötelező ({@code multiplicity = "1"}), így a fajtája mindig egyértelmű. */
    @ArgGroup(exclusive = true, multiplicity = "1")
    Input input;

    /**
     * Az egymást kizáró bemeneti kapcsolók csoportja; pontosan az egyik mező nem {@code null}.
     */
    static final class Input {

        /** A picocli példányosítja. */
        Input() {
        }

        /** Bájtkód bemenet: {@code .jar} vagy class-könyvtár. */
        @Option(names = "--bytecode", paramLabel = "JAR|KÖNYVTÁR",
                description = "Lefordított bemenet: .jar fájl vagy .class fájlokat tartalmazó könyvtár.")
        Path bytecode;

        /** Forráskód bemenet: forráskönyvtár. */
        @Option(names = "--source", paramLabel = "KÖNYVTÁR",
                description = "Forráskód-könyvtár (.java fájlok).")
        Path source;
    }

    /** Függőségek; ismételhető, vagy a rendszer útvonal-elválasztójával ({@code :} / {@code ;}) felsorolható. */
    @Option(names = "--cp", split = "${sys:path.separator}", paramLabel = "ÚTVONAL",
            description = "Függőségek (jar/könyvtár) a típusok feloldásához; ismételhető, vagy"
                    + " elválasztóval (Linux ':', Windows ';') felsorolható.")
    List<Path> classpath = new ArrayList<>();

    /** A gráf hatóköre. */
    @Option(names = "--scope", defaultValue = "WITH_LIBRARY", paramLabel = "HATÓKÖR",
            description = "${COMPLETION-CANDIDATES}. WITH_LIBRARY: a hívott könyvtári metódusok is"
                    + " csúcsok (LIBRARY jelzővel). Alapértelmezés: ${DEFAULT-VALUE}.")
    Scope scope;

    /** A csúcsazonosítók stílusa. */
    @Option(names = "--signature-style", defaultValue = "JVM", paramLabel = "STÍLUS",
            description = "Csúcsazonosító stílusa: ${COMPLETION-CANDIDATES}. JVM = OSA LongName"
                    + " (pkg.Cls.m(I)V), JAVA = olvasható (pkg.Cls.m(int):void). Alapértelmezés: ${DEFAULT-VALUE}.")
    SignatureStyle signatureStyle;

    /** A projekt neve; {@code null} esetén a bemenet nevéből. */
    @Option(names = {"-p", "--project"}, paramLabel = "NÉV",
            description = "Projektnév a kimenet útvonalához és a metaadatokhoz (alapértelmezés: a bemenet neve).")
    String project;

    /** A projekt verziója; {@code null} esetén {@code unknown}. */
    @Option(names = "--project-version", paramLabel = "VERZIÓ",
            description = "Projektverzió (alapértelmezés: unknown).")
    String projectVersion;

    /** A kimeneti könyvtár; {@code null} esetén az alapértelmezett útvonal. */
    @Option(names = {"-o", "--out"}, paramLabel = "KÖNYVTÁR",
            description = "Kimeneti könyvtár (alapértelmezés: results/graphs/<projekt>/<verzió>/<eszköz>-<stratégia>).")
    Path out;

    /** A külső eszközök munkakönyvtára; {@code null} esetén {@code <kimenet>/_work}. */
    @Option(names = "--work-dir", paramLabel = "KÖNYVTÁR",
            description = "Munkakönyvtár a külső eszközök (OSA) nyers kimenetének (alapértelmezés: <kimenet>/_work).")
    Path workDir;

    /** A picocli példányosítja. */
    BuildCommand() {
    }

    /**
     * A gráf előállítása, kiírása és a statisztikák megjelenítése.
     *
     * @return 0 siker esetén; 1, ha a gráfépítés {@link BuildException}-nel nem sikerült
     *         (az ok a hibakimenetre kerül)
     * @throws Exception váratlan hiba (például a kimenet nem írható); a picocli kiírja, kód: 1
     */
    @Override
    public Integer call() throws Exception {
        try {
            CallGraphBuilder builder = parent.registry().require(tool);
            Strategy chosen = chooseStrategy(builder);

            BuildRequest.Builder rb = BuildRequest.builder();
            if (input.bytecode != null) {
                rb.bytecode(input.bytecode);
            } else {
                rb.source(input.source);
            }
            // A projektnév/verzió alapértelmezését a BuildRequest dönti el; a kimenethez abból olvassuk
            BuildRequest probe = rb.strategy(chosen).project(project, projectVersion)
                    .workDir(Path.of(".")).build();
            Path outDir = out != null ? out : Path.of("results", "graphs", probe.project(), probe.projectVersion(),
                    builder.id() + "-" + chosen.name().toLowerCase(Locale.ROOT));

            BuildRequest request = rb.classpath(classpath).scope(scope).signatureStyle(signatureStyle)
                    .workDir(workDir != null ? workDir : outDir.resolve("_work"))
                    .settings(parent.settings()).build();

            System.out.printf("Gráfépítés: %s / %s, bemenet: %s (%s)%n",
                    builder.id(), chosen, request.input(), request.inputKind());
            CallGraph graph = builder.build(request);
            new CsvGraphFormat().write(graph, outDir);

            System.out.printf("Kész %.1f mp alatt → %s%n", graph.metadata().buildMillis() / 1000.0,
                    outDir.toAbsolutePath().normalize());
            StatsPrinter.print(List.of(outDir.getFileName().toString()), List.of(GraphStatistics.of(graph)));
            return 0;
        } catch (BuildException e) {
            System.err.println("Hiba: " + e.getMessage());
            return 1;
        }
    }

    /**
     * A használandó stratégia eldöntése.
     *
     * @param builder a kiválasztott builder
     * @return a {@code --strategy} értéke, ha meg van adva; különben az eszköz egyetlen stratégiája
     *         (a támogatást a builder {@code validate} lépése ellenőrzi)
     * @throws BuildException ha nincs megadva, és az eszköz több stratégiát ismer
     */
    private Strategy chooseStrategy(CallGraphBuilder builder) throws BuildException {
        if (strategy != null) {
            return strategy;
        }
        if (builder.supportedStrategies().size() == 1) {
            return builder.supportedStrategies().iterator().next();
        }
        throw new BuildException("Add meg a stratégiát (--strategy). " + builder.id() + " támogatja: "
                + builder.supportedStrategies());
    }
}
