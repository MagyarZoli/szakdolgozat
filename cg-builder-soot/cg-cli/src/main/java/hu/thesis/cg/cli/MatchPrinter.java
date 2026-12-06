package hu.thesis.cg.cli;

import hu.thesis.cg.core.match.MatchLevel;
import hu.thesis.cg.core.match.MatchReport;
import hu.thesis.cg.core.match.UnmatchedReason;
import hu.thesis.cg.core.model.MethodFlag;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Párosítási összesítés kiírása a konzolra ({@code cg match} és {@code cg compare} közös része).
 *
 * <p>Három blokk: a fő mutatók, a sikeres párosítások szintenként, és a sikertelenek okonként,
 * mellettük a leggyakoribb nyelvi jelzőkkel.</p>
 */
final class MatchPrinter {

    /** Nem példányosítható segédosztály. */
    private MatchPrinter() {
    }

    /**
     * Az összesítés kiírása a standard kimenetre.
     *
     * @param r az összesítés
     */
    static void print(MatchReport r) {
        line("lekérdezett metódusok", r.queryCount());
        line("párosítva", r.matchedCount());
        System.out.printf(Locale.ROOT, "%-34s%9.1f%%%n", "párosítási arány", r.matchRate() * 100);
        System.out.printf(Locale.ROOT, "%-34s%9.1f%%%n", "célok lefedettsége", r.targetCoverage() * 100);
        if (r.matchedByLine() > 0) {
            line("  sorinformáció döntött", r.matchedByLine());
        }
        if (r.targetsMatchedMoreThanOnce() > 0) {
            line("  többször párosított cél", r.targetsMatchedMoreThanOnce());
        }

        System.out.println("párosítva szintenként:");
        for (MatchLevel l : MatchLevel.values()) {
            Integer c = r.byLevel().get(l);
            if (c != null) {
                line("  " + l, c);
            }
        }
        if (!r.byReason().isEmpty()) {
            System.out.println("párosítatlan okonként:");
            for (UnmatchedReason reason : UnmatchedReason.values()) {
                Integer c = r.byReason().get(reason);
                if (c != null) {
                    System.out.printf("%-34s%10d  %s%n", "  " + reason, c,
                            hints(r.byReasonAndHint().getOrDefault(reason, Map.of())));
                }
            }
        }
    }

    /**
     * Egy név–érték sor.
     *
     * @param label a felirat
     * @param value az érték
     */
    private static void line(String label, int value) {
        System.out.printf("%-34s%10d%n", label, value);
    }

    /**
     * A nyelvi jelzők rövid felsorolása csökkenő gyakoriság szerint.
     *
     * @param hints jelző → darab
     * @return például {@code [INNER_CLASS 12, LAMBDA 5]}, vagy üres szöveg
     */
    private static String hints(Map<MethodFlag, Integer> hints) {
        if (hints.isEmpty()) {
            return "";
        }
        return hints.entrySet().stream()
                .sorted(Map.Entry.<MethodFlag, Integer>comparingByValue().reversed())
                .map(e -> e.getKey() + " " + e.getValue())
                .collect(Collectors.joining(", ", "[", "]"));
    }
}
