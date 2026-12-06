package hu.thesis.cg.core.match;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lépcsőzetes metóduspárosító: egy rögzített célhalmazhoz (például egy gráf alkalmazáscsúcsaihoz)
 * keres párt tetszőleges lekérdezett metódusokhoz.
 */
public final class MethodMatcher {

    /** Az alapértelmezett sortűrés (sorokban). */
    public static final int DEFAULT_LINE_TOLERANCE = 5;
    /** Szintenként: kulcs → célok. */
    private final Map<MatchLevel, Map<String, List<MethodRef>>> index = new EnumMap<>(MatchLevel.class);
    /** A célok normalizált osztálynevei (az okok megállapításához). */
    private final Set<String> classes = new HashSet<>();
    /** Normalizált osztálynév → a benne lévő normalizált metódusnevek. */
    private final Map<String, Set<String>> namesByClass = new HashMap<>();
    /** A sortűrés. */
    private final int lineTolerance;
    /** A célok száma. */
    private final int targetCount;

    /**
     * Párosító létrehozása; az indexek itt épülnek fel.
     */
    public MethodMatcher(Collection<MethodRef> targets, int lineTolerance) {
        this.lineTolerance = lineTolerance;
        this.targetCount = targets.size();
        for (MatchLevel level : MatchLevel.values()) {
            index.put(level, new HashMap<>());
        }
        for (MethodRef t : targets) {
            for (MatchLevel level : MatchLevel.values()) {
                for (String k : level.targetKeys(t)) {
                    index.get(level).computeIfAbsent(k, x -> new ArrayList<>()).add(t);
                }
            }
            if (t.signature() != null) {
                String c = MatchLevel.normClass(t.signature().className());
                classes.add(c);
                namesByClass.computeIfAbsent(c, x -> new HashSet<>()).add(MatchLevel.normName(t.signature()));
            }
        }
    }

    /**
     * A célok száma (a lefedettség számításához).
     */
    public int targetCount() {
        return targetCount;
    }

    /**
     * Egy metódus párosítása.
     */
    public MatchOutcome match(MethodRef query) {
        for (MatchLevel level : MatchLevel.values()) {
            String key = level.queryKey(query);
            if (key == null) {
                continue;
            }
            List<MethodRef> candidates = index.get(level).getOrDefault(key, List.of());
            if (candidates.isEmpty()) {
                continue;
            }
            candidates = preferNonSynthetic(candidates);
            if (candidates.size() == 1) {
                return MatchOutcome.matched(query, candidates.get(0), level, false);
            }
            MethodRef byLine = disambiguateByLine(query, candidates);
            if (byLine != null) {
                return MatchOutcome.matched(query, byLine, level, true);
            }
            return MatchOutcome.unmatched(query, level, UnmatchedReason.AMBIGUOUS,
                    candidates.stream().map(MethodRef::id).toList());
        }
        return MatchOutcome.unmatched(query, null, reasonFor(query), List.of());
    }

    /**
     * Több metódus párosítása, a bemenet sorrendjében.
     */
    public List<MatchOutcome> matchAll(Collection<MethodRef> queries) {
        return queries.stream().map(this::match).toList();
    }

    /**
     * Ha van nem szintetikus jelölt, csak azok maradnak.
     */
    private static List<MethodRef> preferNonSynthetic(List<MethodRef> candidates) {
        List<MethodRef> real = candidates.stream().filter(c -> !c.synthetic()).toList();
        return real.isEmpty() ? candidates : real;
    }

    /**
     * Döntés a sorinformáció alapján.
     */
    private MethodRef disambiguateByLine(MethodRef query, List<MethodRef> candidates) {
        if (lineTolerance < 0 || query.line() < 0) {
            return null;
        }
        MethodRef best = null;
        int bestDist = Integer.MAX_VALUE;
        boolean tie = false;
        for (MethodRef c : candidates) {
            if (c.line() < 0 || (query.file() != null && c.file() != null && !query.file().equals(c.file()))) {
                continue;
            }
            int d = Math.abs(c.line() - query.line());
            if (d < bestDist) {
                best = c;
                bestDist = d;
                tie = false;
            } else if (d == bestDist) {
                tie = true;
            }
        }
        return best != null && !tie && bestDist <= lineTolerance ? best : null;
    }

    /**
     * A sikertelenség okának megállapítása, ha egyik szinten sem volt jelölt.
     */
    private UnmatchedReason reasonFor(MethodRef query) {
        if (query.signature() == null) {
            return UnmatchedReason.UNPARSABLE_ID;
        }
        String c = MatchLevel.normClass(query.signature().className());
        if (!classes.contains(c)) {
            return UnmatchedReason.CLASS_NOT_IN_GRAPH;
        }
        if (!namesByClass.get(c).contains(MatchLevel.normName(query.signature()))) {
            return UnmatchedReason.METHOD_NOT_IN_GRAPH;
        }
        return UnmatchedReason.SIGNATURE_MISMATCH;
    }
}
