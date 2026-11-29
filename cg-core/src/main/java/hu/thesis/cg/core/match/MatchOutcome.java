package hu.thesis.cg.core.match;

import hu.thesis.cg.core.model.MethodFlag;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Egy metódus párosításának eredménye.
 */
public record MatchOutcome(MethodRef query, MethodRef target, MatchLevel level, boolean byLine,
                           UnmatchedReason reason, List<String> candidates) {

    /** Legfeljebb ennyi jelölt kerül a kimenetbe. */
    public static final int MAX_CANDIDATES = 5;

    /**
     * Kompakt konstruktor: ellenőrzi a következetességet.
     */
    public MatchOutcome {
        Objects.requireNonNull(query, "query");
        if ((target == null) == (reason == null)) {
            throw new IllegalArgumentException("Pontosan a target vagy a reason legyen kitöltve");
        }
        candidates = candidates == null ? List.of() : List.copyOf(candidates.subList(0, Math.min(MAX_CANDIDATES, candidates.size())));
    }

    /**
     * Sikeres párosítás.
     */
    static MatchOutcome matched(MethodRef query, MethodRef target, MatchLevel level, boolean byLine) {
        return new MatchOutcome(query, target, level, byLine, null, List.of());
    }

    /**
     * Sikertelen párosítás.
     */
    static MatchOutcome unmatched(MethodRef query, MatchLevel level, UnmatchedReason reason, List<String> candidates) {
        return new MatchOutcome(query, null, level, false, reason, candidates);
    }

    /**
     * Sikerült-e a párosítás.
     */
    public boolean matched() {
        return target != null;
    }

    /**
     * A párosítandó metódus névből eldönthető nyelvi jelzői (konstruktor, inicializáló, lambda,
     * belső vagy anonim osztály) a kategorizáláshoz.
     */
    public Set<MethodFlag> hints() {
        return query.signature() == null ? EnumSet.noneOf(MethodFlag.class) : MethodFlag.fromNames(query.signature());
    }
}
