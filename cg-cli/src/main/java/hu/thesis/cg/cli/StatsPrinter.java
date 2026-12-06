package hu.thesis.cg.cli;

import hu.thesis.cg.core.model.CallKind;
import hu.thesis.cg.core.model.MethodFlag;
import hu.thesis.cg.core.stats.GraphStatistics;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Statisztikák táblázatos kiírása a konzolra: soronként egy mutató, oszloponként egy gráf.
 *
 * <p>Három blokkból áll: az általános mutatók, az élek hívásfajta szerint, és a csúcsok jelző
 * szerint. Az utóbbi kettőben csak azok a sorok jelennek meg, amelyek legalább egy gráfban
 * előfordulnak.</p>
 */
final class StatsPrinter {

    /** Nem példányosítható segédosztály. */
    private StatsPrinter() {
    }

    /**
     * A táblázat kiírása a standard kimenetre.
     *
     * @param names az oszlopok fejléce, gráfonként egy (azonos sorrendben a {@code stats}-szal)
     * @param stats a gráfok statisztikái
     */
    static void print(List<String> names, List<GraphStatistics> stats) {
        StringBuilder head = new StringBuilder(String.format("%-28s", "MUTATÓ"));
        names.forEach(n -> head.append(String.format("%16s", n)));
        System.out.println(head);

        row("csúcsok", stats, GraphStatistics::nodes);
        row("  alkalmazás", stats, GraphStatistics::applicationNodes);
        row("  könyvtári", stats, GraphStatistics::libraryNodes);
        row("  izolált", stats, GraphStatistics::isolatedNodes);
        row("élek (hívási helyek)", stats, GraphStatistics::edges);
        row("hívó–hívott párok", stats, GraphStatistics::distinctCallPairs);
        row("hurokél (rekurzió)", stats, GraphStatistics::selfLoops);
        row("kölcsönös hívás (2-kör)", stats, GraphStatistics::mutualCallPairs);
        row("max. kifok", stats, GraphStatistics::maxOutDegree);
        row("max. befok", stats, GraphStatistics::maxInDegree);
        row("átl. kifok (alkalmazás)", stats,
                s -> String.format(Locale.ROOT, "%.2f", s.avgOutDegreeApplication()));

        System.out.println("-- élek fajta szerint");
        for (CallKind k : CallKind.values()) {
            if (stats.stream().anyMatch(s -> s.edgeKindCounts().containsKey(k))) {
                row("  " + k, stats, s -> s.edgeKindCounts().getOrDefault(k, 0));
            }
        }
        System.out.println("-- csúcsok jelző szerint");
        for (MethodFlag f : MethodFlag.values()) {
            if (stats.stream().anyMatch(s -> s.flagCounts().containsKey(f))) {
                row("  " + f, stats, s -> s.flagCounts().getOrDefault(f, 0));
            }
        }
    }

    /**
     * Egy táblázatsor kiírása.
     *
     * @param label a mutató neve (28 karakter széles, balra igazítva)
     * @param stats a gráfok statisztikái
     * @param value a mutató értékét kiolvasó függvény (16 karakter széles, jobbra igazítva)
     */
    private static void row(String label, List<GraphStatistics> stats, Function<GraphStatistics, Object> value) {
        StringBuilder sb = new StringBuilder(String.format("%-28s", label));
        stats.forEach(s -> sb.append(String.format("%16s", value.apply(s))));
        System.out.println(sb);
    }
}
