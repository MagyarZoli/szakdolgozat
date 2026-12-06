package hu.thesis.cg.cli;

import hu.thesis.cg.core.io.CsvGraphFormat;
import hu.thesis.cg.core.match.GraphComparison;
import hu.thesis.cg.core.match.MethodMatcher;
import hu.thesis.cg.core.model.CallGraph;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.Callable;

/**
 * {@code cg compare}: két gráf összevetése: csúcspárosítás és élátfedés.
 *
 * <p>Tipikusan ugyanannak a projektverziónak a két stratégiával készült gráfja: A = OSA
 * (deklarált típus), B = Soot (CHA). A B csúcsait párosítja A csúcsaihoz, majd megszámolja a közös,
 * a csak A-ban és a csak B-ben lévő hívó–hívott párokat.</p>
 *
 * <p>Kimenet: alapértelmezésben a két gráfkönyvtár közös szülőjében
 * {@code compare-<A>-vs-<B>/}; fájljait lásd {@link GraphComparison#write}.</p>
 */
@Command(name = "compare",
        mixinStandardHelpOptions = true,
        description = "Két gráf összevetése: csúcspárosítás és közös / eltérő élek.",
        footer = {"",
                "Példa:",
                "  cg compare results/graphs/proj/1.0/osa-declared_type results/graphs/proj/1.0/soot-cha"})
final class CompareCommand implements Callable<Integer> {

    /** Az „A” gráf könyvtára. */
    @Parameters(index = "0", paramLabel = "GRÁF_A", description = "Az egyik gráf (a párosítás célja).")
    Path graphA;

    /** A „B” gráf könyvtára. */
    @Parameters(index = "1", paramLabel = "GRÁF_B", description = "A másik gráf (ennek csúcsait párosítjuk A-hoz).")
    Path graphB;

    /** A sortűrés. */
    @Option(names = "--line-tolerance", defaultValue = "" + MethodMatcher.DEFAULT_LINE_TOLERANCE, paramLabel = "N",
            description = "Több jelöltnél a sorinformáció tűrése sorokban (alapértelmezés: ${DEFAULT-VALUE}).")
    int lineTolerance;

    /** A kimeneti könyvtár. */
    @Option(names = {"-o", "--out"}, paramLabel = "KÖNYVTÁR",
            description = "Kimeneti könyvtár (alapértelmezés: <közös szülő>/compare-<A>-vs-<B>).")
    Path out;

    /** A picocli példányosítja. */
    CompareCommand() {
    }

    /**
     * A két gráf beolvasása, összevetése, kiírása és az összesítés megjelenítése.
     *
     * @return mindig 0
     * @throws Exception ha valamelyik gráf nem olvasható; a picocli kiírja, kód: 1
     */
    @Override
    public Integer call() throws Exception {
        CsvGraphFormat format = new CsvGraphFormat();
        CallGraph a = format.read(graphA);
        CallGraph b = format.read(graphB);
        GraphComparison cmp = new GraphComparison(a, b, lineTolerance);

        String nameA = name(a);
        String nameB = name(b);
        Path parent = graphA.toAbsolutePath().normalize().getParent();
        Path outDir = out != null ? out : parent.resolve("compare-" + nameA + "-vs-" + nameB);
        cmp.write(outDir);

        System.out.printf("Összevetés: A = %s (%d csúcs), B = %s (%d csúcs)%n",
                nameA, a.nodeCount(), nameB, b.nodeCount());
        System.out.println("-- csúcsok (B párosítása A-hoz)");
        MatchPrinter.print(cmp.nodeReport());
        System.out.println("-- élek (hívó–hívott párok)");
        System.out.printf("%-34s%10d%n", "A párjai", cmp.pairsACount());
        System.out.printf("%-34s%10d%n", "B párjai", cmp.pairsBCount());
        System.out.printf("%-34s%10d%n", "közös", cmp.commonCount());
        System.out.printf("%-34s%10d%n", "csak A-ban", cmp.onlyACount());
        System.out.printf("%-34s%10d%n", "csak B-ben", cmp.onlyBCount());
        System.out.printf("%-34s%10d%n", "  ebből párosítatlan végponttal", cmp.onlyBUnmappedCount());
        System.out.printf(Locale.ROOT, "%-34s%10.3f%n", "Jaccard-hasonlóság", cmp.edgeJaccard());
        System.out.println("Kimenet: " + outDir);
        return 0;
    }

    /**
     * Rövid név a gráf metaadataiból.
     *
     * @param g a gráf
     * @return {@code <eszköz>-<stratégia>}, például {@code soot-cha}
     */
    private static String name(CallGraph g) {
        return g.metadata().tool() + "-" + g.metadata().strategy().name().toLowerCase(Locale.ROOT);
    }
}
