package hu.thesis.cg.core.match;

import hu.thesis.cg.core.io.Csv;
import hu.thesis.cg.core.io.FlatJson;
import hu.thesis.cg.core.model.MethodFlag;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Párosítási eredmények összesítése és kiírása.
 */
public final class MatchReport {

    /** Az eredmények a lekérdezés sorrendjében. */
    private final List<MatchOutcome> outcomes;
    /** A célok (gráfcsúcsok) száma. */
    private final int targetCount;
    /** Sikeres párosítások száma. */
    private final int matched;
    /** Szintenként a sikeres párosítások. */
    private final Map<MatchLevel, Integer> byLevel = new EnumMap<>(MatchLevel.class);
    /** Okonként a sikertelenek. */
    private final Map<UnmatchedReason, Integer> byReason = new EnumMap<>(UnmatchedReason.class);
    /** Okonként és nyelvi jelzőnként a sikertelenek (egy metódus több jelzőnél is számít). */
    private final Map<UnmatchedReason, Map<MethodFlag, Integer>> byReasonAndHint = new EnumMap<>(UnmatchedReason.class);
    /** A sorinformációval eldöntött párosítások száma. */
    private final int byLine;
    /** Hány különböző cél kapott párt. */
    private final int distinctTargets;
    /** Hány cél kapott egynél több párt (például ismétlődő adathalmaz-sorok miatt). */
    private final int targetsMatchedMoreThanOnce;

    /**
     * Összesítés készítése.
     */
    public MatchReport(List<MatchOutcome> outcomes, int targetCount) {
        this.outcomes = List.copyOf(outcomes);
        this.targetCount = targetCount;
        Map<String, Integer> perTarget = new HashMap<>();
        int m = 0;
        int line = 0;
        for (MatchOutcome o : outcomes) {
            if (o.matched()) {
                m++;
                byLevel.merge(o.level(), 1, Integer::sum);
                perTarget.merge(o.target().id(), 1, Integer::sum);
                if (o.byLine()) {
                    line++;
                }
            } else {
                byReason.merge(o.reason(), 1, Integer::sum);
                Map<MethodFlag, Integer> hints = byReasonAndHint.computeIfAbsent(o.reason(),
                        r -> new EnumMap<>(MethodFlag.class));
                o.hints().forEach(h -> hints.merge(h, 1, Integer::sum));
            }
        }
        this.matched = m;
        this.byLine = line;
        this.distinctTargets = perTarget.size();
        this.targetsMatchedMoreThanOnce = (int) perTarget.values().stream().filter(c -> c > 1).count();
    }

    /** Az eredmények.*/
    public List<MatchOutcome> outcomes() {
        return outcomes;
    }

    /** A lekérdezések száma. */
    public int queryCount() {
        return outcomes.size();
    }

    /** A célok száma. */
    public int targetCount() {
        return targetCount;
    }

    /** A sikeres párosítások száma. */
    public int matchedCount() {
        return matched;
    }

    /** Párosítási arány. */
    public double matchRate() {
        return outcomes.isEmpty() ? 0 : (double) matched / outcomes.size();
    }

    /** Lefedettség a célok oldalán. */
    public double targetCoverage() {
        return targetCount == 0 ? 0 : (double) distinctTargets / targetCount;
    }

    /** Szintenkénti bontás. */
    public Map<MatchLevel, Integer> byLevel() {
        return Collections.unmodifiableMap(byLevel);
    }

    /** Okonkénti bontás. */
    public Map<UnmatchedReason, Integer> byReason() {
        return Collections.unmodifiableMap(byReason);
    }

    /** Okonként és nyelvi jelzőnként a sikertelenek. */
    public Map<UnmatchedReason, Map<MethodFlag, Integer>> byReasonAndHint() {
        return Collections.unmodifiableMap(byReasonAndHint);
    }

    /** A sorinformációval eldöntött párosítások száma. */
    public int matchedByLine() {
        return byLine;
    }

    /** Hány cél kapott egynél több párt. */
    public int targetsMatchedMoreThanOnce() {
        return targetsMatchedMoreThanOnce;
    }

    /** A mutatók lapos táblában, a match-summary.json kulcsaival. */
    public Map<String, Object> summary() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("queries", queryCount());
        m.put("targets", targetCount);
        m.put("matched", matched);
        m.put("matchRate", round(matchRate()));
        m.put("targetCoverage", round(targetCoverage()));
        m.put("matchedByLine", byLine);
        m.put("targetsMatchedMoreThanOnce", targetsMatchedMoreThanOnce);
        for (MatchLevel l : MatchLevel.values()) {
            m.put("level." + l.name(), byLevel.getOrDefault(l, 0));
        }
        for (UnmatchedReason r : UnmatchedReason.values()) {
            m.put("reason." + r.name(), byReason.getOrDefault(r, 0));
            byReasonAndHint.getOrDefault(r, Map.of())
                    .forEach((h, c) -> m.put("reason." + r.name() + "." + h.name(), c));
        }
        return m;
    }

    /**
     * Kiírás a megadott könyvtárba (matches.csv és match-summary.json).
     */
    public void write(Path dir) throws IOException {
        write(dir, "matches.csv", "match-summary.json", Map.of());
    }

    /**
     * Kiírás egyedi fájlnevekkel és további összesítő mezőkkel (a GraphComparison használja).
     */
    void write(Path dir, String csvName, String summaryName, Map<String, Object> extra) throws IOException {
        Files.createDirectories(dir);
        try (BufferedWriter w = Files.newBufferedWriter(dir.resolve(csvName), StandardCharsets.UTF_8)) {
            w.write("query_id,status,level,by_line,reason,target_id,hints,candidates");
            w.newLine();
            for (MatchOutcome o : outcomes) {
                w.write(Csv.row(o.query().id(),
                        o.matched() ? "MATCHED" : "UNMATCHED",
                        o.level() == null ? "" : o.level().name(),
                        o.byLine(),
                        o.reason() == null ? "" : o.reason().name(),
                        o.matched() ? o.target().id() : "",
                        o.hints().stream().map(Enum::name).collect(Collectors.joining("|")),
                        String.join("|", o.candidates())));
                w.newLine();
            }
        }
        if (summaryName != null) {
            Map<String, Object> s = summary();
            s.putAll(extra);
            Files.writeString(dir.resolve(summaryName), FlatJson.write(s), StandardCharsets.UTF_8);
        }
    }

    /** Kerekítés négy tizedesre a kiíráshoz. */
    private static double round(double v) {
        return Math.round(v * 10_000) / 10_000.0;
    }
}
