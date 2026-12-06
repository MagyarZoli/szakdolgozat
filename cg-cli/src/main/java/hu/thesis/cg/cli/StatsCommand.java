package hu.thesis.cg.cli;

import hu.thesis.cg.core.io.CsvGraphFormat;
import hu.thesis.cg.core.stats.GraphStatistics;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;

/**
 * {@code cg stats}: egy vagy több korábban előállított gráf statisztikái, egymás melletti oszlopokban.
 *
 * <p>Tipikus használat: ugyanarra a projektverzióra az OSA (deklarált típus) és a Soot (CHA)
 * gráf gyors összevetése (K1 előkészítése). Az oszlopfejléc {@code <eszköz>-<stratégia>},
 * a {@code meta.json} alapján.</p>
 */
@Command(name = "stats",
        mixinStandardHelpOptions = true,
        description = "Gráfstatisztikák; több gráf esetén egymás melletti oszlopokban.",
        footer = {"",
                "Példa:",
                "  cg stats results/graphs/proj/1.0/osa-declared_type \\",
                "           results/graphs/proj/1.0/soot-cha"})
final class StatsCommand implements Callable<Integer> {

    /** A {@code cg build} kimeneti könyvtárai; legalább egy kötelező. */
    @Parameters(arity = "1..*", paramLabel = "GRÁF_KÖNYVTÁR",
            description = "A 'cg build' kimeneti könyvtára(i) (nodes.csv, edges.csv, meta.json).")
    List<Path> graphDirs;

    /** A picocli példányosítja. */
    StatsCommand() {
    }

    /**
     * A gráfok beolvasása és a statisztikák kiírása.
     *
     * @return mindig 0
     * @throws Exception ha egy könyvtár nem olvasható vagy hibás formátumú; a picocli kiírja, kód: 1
     */
    @Override
    public Integer call() throws Exception {
        CsvGraphFormat format = new CsvGraphFormat();
        List<String> names = new ArrayList<>();
        List<GraphStatistics> stats = new ArrayList<>();
        for (Path dir : graphDirs) {
            var graph = format.read(dir);
            names.add(graph.metadata().tool() + "-" + graph.metadata().strategy().name().toLowerCase(Locale.ROOT));
            stats.add(GraphStatistics.of(graph));
        }
        StatsPrinter.print(names, stats);
        return 0;
    }
}
