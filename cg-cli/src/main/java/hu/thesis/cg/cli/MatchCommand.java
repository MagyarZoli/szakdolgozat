package hu.thesis.cg.cli;

import hu.thesis.cg.core.io.CsvGraphFormat;
import hu.thesis.cg.core.match.DatasetReader;
import hu.thesis.cg.core.match.MatchReport;
import hu.thesis.cg.core.match.MethodMatcher;
import hu.thesis.cg.core.match.MethodRef;
import hu.thesis.cg.core.model.CallGraph;
import hu.thesis.cg.core.model.MethodNode;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * {@code cg match}: egy gráf csúcsainak párosítása a metódus szintű adathalmaz metódusaival.
 *
 * <p>A párosítás célhalmaza a gráf <b>alkalmazáscsúcsai</b> (a könyvtári csúcsok kimaradnak, mert
 * az adathalmazban csak az elemzett rendszer metódusai szerepelnek). A lekérdezések az adathalmaz
 * sorai, a megadott szűrők után.</p>
 *
 * <p>Kimenet: {@code <gráf>/match/matches.csv} és {@code match-summary.json}, valamint összesítés a
 * konzolon. Ha a párosítási arány a {@code --min-rate} alatt van, figyelmeztetést ír (az M3
 * mérföldkő célja 80%), de a kilépési kód 0 marad, mert ez mérési eredmény, nem hiba.</p>
 */
@Command(name = "match",
        mixinStandardHelpOptions = true,
        description = "Gráfcsúcsok párosítása az adathalmaz metódusaival (párosítási arány, okok).",
        footer = {"",
                "Példák:",
                "  cg match results/graphs/proj/1.0/soot-cha \\",
                "           --dataset data/dataset/proj-1.0-Method.csv",
                "  cg match results/graphs/proj/1.0/soot-cha --dataset data/dataset/all.csv \\",
                "           --filter Project=proj --filter Version=1.0"})
final class MatchCommand implements Callable<Integer> {

    /** A {@code cg build} kimeneti könyvtára. */
    @Parameters(index = "0", paramLabel = "GRÁF_KÖNYVTÁR", description = "A 'cg build' kimeneti könyvtára.")
    Path graphDir;

    /** Az adathalmaz CSV-fájlja. */
    @Option(names = {"-d", "--dataset"}, required = true, paramLabel = "CSV",
            description = "A metódus szintű adathalmaz CSV-fájlja (fejléccel, vessző elválasztóval).")
    Path dataset;

    /** Az azonosítóoszlop neve. */
    @Option(names = "--id-column", defaultValue = "LongName", paramLabel = "OSZLOP",
            description = "A metódusazonosító oszlopa (alapértelmezés: ${DEFAULT-VALUE}).")
    String idColumn;

    /** A fájloszlop neve. */
    @Option(names = "--file-column", defaultValue = "Path", paramLabel = "OSZLOP",
            description = "A forrásfájl oszlopa, ha van (alapértelmezés: ${DEFAULT-VALUE}).")
    String fileColumn;

    /** A soroszlop neve. */
    @Option(names = "--line-column", defaultValue = "Line", paramLabel = "OSZLOP",
            description = "A kezdősor oszlopa, ha van (alapértelmezés: ${DEFAULT-VALUE}).")
    String lineColumn;

    /** Sorszűrők. */
    @Option(names = "--filter", paramLabel = "OSZLOP=ÉRTÉK",
            description = "Csak az ilyen értékű sorok (ismételhető; mind teljesüljön).")
    Map<String, String> filters = new LinkedHashMap<>();

    /** A sortűrés. */
    @Option(names = "--line-tolerance", defaultValue = "" + MethodMatcher.DEFAULT_LINE_TOLERANCE, paramLabel = "N",
            description = "Több jelöltnél a sorinformáció tűrése sorokban; negatív: kikapcsolva"
                    + " (alapértelmezés: ${DEFAULT-VALUE}).")
    int lineTolerance;

    /** A kimeneti könyvtár. */
    @Option(names = {"-o", "--out"}, paramLabel = "KÖNYVTÁR",
            description = "Kimeneti könyvtár (alapértelmezés: <gráf>/match).")
    Path out;

    /** A figyelmeztetési küszöb. */
    @Option(names = "--min-rate", defaultValue = "0.8", paramLabel = "ARÁNY",
            description = "Figyelmeztet, ha a párosítási arány ez alatt van (alapértelmezés: ${DEFAULT-VALUE}).")
    double minRate;

    /** A picocli példányosítja. */
    MatchCommand() {
    }

    /**
     * A gráf és az adathalmaz beolvasása, a párosítás, a kiírás és az összesítés megjelenítése.
     *
     * @return mindig 0 (az alacsony arány nem hiba, csak figyelmeztetés)
     * @throws Exception ha a gráf vagy az adathalmaz nem olvasható; a picocli kiírja, kód: 1
     */
    @Override
    public Integer call() throws Exception {
        CallGraph graph = new CsvGraphFormat().read(graphDir);
        List<MethodRef> targets = graph.nodes().stream()
                .filter(MethodNode::isApplication).map(MethodRef::of).toList();
        List<MethodRef> queries = new DatasetReader(
                new DatasetReader.Columns(idColumn, fileColumn, lineColumn), filters).read(dataset);

        MethodMatcher matcher = new MethodMatcher(targets, lineTolerance);
        MatchReport report = new MatchReport(matcher.matchAll(queries), matcher.targetCount());
        Path outDir = out != null ? out : graphDir.resolve("match");
        report.write(outDir);

        System.out.printf("Párosítás: %d adathalmaz-metódus → %d alkalmazáscsúcs (%s-%s)%n",
                report.queryCount(), report.targetCount(), graph.metadata().tool(),
                graph.metadata().strategy().name().toLowerCase(Locale.ROOT));
        MatchPrinter.print(report);
        System.out.println("Kimenet: " + outDir.toAbsolutePath().normalize());
        if (report.matchRate() < minRate) {
            System.out.printf(Locale.ROOT, "FIGYELEM: a párosítási arány (%.1f%%) a küszöb (%.0f%%) alatt van.%n",
                    report.matchRate() * 100, minRate * 100);
        }
        return 0;
    }
}
