package hu.thesis.cg.core.match;

import hu.thesis.cg.core.model.MethodFlag;
import hu.thesis.cg.core.signature.MethodSignature;
import hu.thesis.cg.core.signature.SignatureStyle;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A lépcsőzetes párosító tesztjei: minden szintre egy jellemző eltérés, minden okra egy eset.
 * A célok a bájtkód alapú (Soot) gráf alakját követik,
 * a lekérdezések egy forrás alapú eszköz vagy az adathalmaz lehetséges alakjait.
 */
class MethodMatcherTest {

    /**
     * Cél létrehozása JVM-stílusú azonosítóval.
     */
    private static MethodRef target(String cls, String name, List<String> params, String ret, int line) {
        MethodSignature s = new MethodSignature(cls, name, params, ret);
        return new MethodRef(SignatureStyle.JVM.format(s), s, "X.java", line, false);
    }

    /** A közös célhalmaz, a mintaprogramhoz hasonló elemekkel. */
    private final List<MethodRef> targets = List.of(
            target("p.Features", "print", List.of("int"), "java.lang.String", 10),
            target("p.Features", "print", List.of("java.lang.String"), "java.lang.String", 20),
            target("p.Features", "sum", List.of("int[]"), "int", 30),
            target("p.Features$Box", "map", List.of("java.util.function.Function"), "p.Features$Box", 40),
            target("p.Features$Logger", "<init>", List.of("p.Features"), "void", 50),
            target("p.Features$Op", "<init>", List.of("java.lang.String", "int", "int"), "void", 60),
            target("p.Util", "join", List.of("java.util.List"), "java.lang.String", 70),
            target("p.Util", "pick", List.of("java.lang.Comparable"), "java.lang.Object", 80),
            // Két azonos normalizált kulcsú cél (belső osztály p.Dup$In és csomag p.Dup + osztály In):
            // csak a sor dönthet köztük
            target("p.Dup$In", "f", List.of("int"), "void", 100),
            target("p.Dup.In", "f", List.of("int"), "void", 200));

    /** A párosító a fenti célokkal, alapértelmezett sortűréssel. */
    private final MethodMatcher matcher = new MethodMatcher(targets, MethodMatcher.DEFAULT_LINE_TOLERANCE);

    /**
     * Segéd: egy azonosító párosítása.
     */
    private MatchOutcome match(String id, int line) {
        return matcher.match(MethodRef.parse(id, "X.java", line));
    }

    /** Azonos szöveg: EXACT. */
    @Test
    void exact() {
        MatchOutcome o = match("p.Features.print(I)Ljava/lang/String;", -1);
        assertEquals(MatchLevel.EXACT, o.level());
        assertTrue(o.matched());
    }

    /** Java-stílus, belső osztály ponttal, generikus paraméter és visszatérés: NORMALIZED. */
    @Test
    void normalizedHandlesStyleInnerClassAndGenerics() {
        MatchOutcome o = match("p.Features.Box.map(java.util.function.Function<? super T,? extends R>):p.Features.Box<R>", -1);
        assertEquals(MatchLevel.NORMALIZED, o.level());
        assertEquals("p.Features$Box.map(Ljava/util/function/Function;)Lp/Features$Box;", o.target().id());
    }

    /** Varargs jelölés: int... = int[]. */
    @Test
    void varargs() {
        assertEquals(MatchLevel.NORMALIZED, match("p.Features.sum(int...):int", -1).level());
    }

    /** Hiányzó visszatérési típus (Java-stílusnál void-nak értelmeződik): NO_RETURN_TYPE. */
    @Test
    void missingReturnType() {
        MatchOutcome o = match("p.Features.print(java.lang.String)", -1);
        assertEquals(MatchLevel.NO_RETURN_TYPE, o.level());
        assertEquals(20, o.target().line());
    }

    /** Belső osztály konstruktora, a forrásban az osztály nevével és rejtett paraméter nélkül. */
    @Test
    void innerClassConstructorWithoutOuterParameter() {
        MatchOutcome o = match("p.Features.Logger.Logger()", -1);
        assertEquals(MatchLevel.IMPLICIT_PARAMS, o.level());
        assertEquals("p.Features$Logger.<init>(Lp/Features;)V", o.target().id());
    }

    /** Enum konstruktor a fordító által betett (String, int) nélkül. */
    @Test
    void enumConstructor() {
        assertEquals(MatchLevel.IMPLICIT_PARAMS, match("p.Features$Op.<init>(I)V", -1).level());
    }

    /** Csomag nélküli (fel nem oldott) típusnév: SIMPLE_TYPES. */
    @Test
    void simpleTypeNames() {
        assertEquals(MatchLevel.SIMPLE_TYPES, match("p.Util.join(List):String", -1).level());
    }

    /** Típusváltozó eltérő törlése (korlát helyett Object): csak a paraméterszám egyezik. */
    @Test
    void typeVariableFallsBackToArity() {
        MatchOutcome o = match("p.Util.pick(TT;)TT;", -1);
        assertEquals(MatchLevel.ARITY, o.level());
        assertTrue(o.matched());
    }

    /** Két azonos kulcsú jelölt: a sor dönt (a 198-as sor a 200-ashoz van közel). */
    @Test
    void lineDisambiguates() {
        MatchOutcome o = match("p.Dup.In.f(int):void", 198);
        assertTrue(o.matched());
        assertTrue(o.byLine());
        assertEquals(200, o.target().line());
    }

    /** Két azonos kulcsú jelölt, sor nélkül: AMBIGUOUS, a jelöltek felsorolva. */
    @Test
    void ambiguousWithoutLine() {
        MatchOutcome o = match("p.Dup.In.f(int):void", -1);
        assertFalse(o.matched());
        assertEquals(UnmatchedReason.AMBIGUOUS, o.reason());
        assertEquals(2, o.candidates().size());
    }

    /** Az okok: hiányzó osztály (anonim jelzővel), hiányzó név, eltérő paraméterlista, értelmezhetetlen azonosító. */
    @Test
    void unmatchedReasons() {
        MatchOutcome missingClass = match("p.Features$1.compare(Ljava/lang/String;Ljava/lang/String;)I", -1);
        assertEquals(UnmatchedReason.CLASS_NOT_IN_GRAPH, missingClass.reason());
        assertTrue(missingClass.hints().contains(MethodFlag.ANONYMOUS_CLASS));
        assertNull(missingClass.level());

        assertEquals(UnmatchedReason.METHOD_NOT_IN_GRAPH, match("p.Features.nope()V", -1).reason());
        assertEquals(UnmatchedReason.SIGNATURE_MISMATCH, match("p.Features.print(DD)Ljava/lang/String;", -1).reason());
        assertEquals(UnmatchedReason.UNPARSABLE_ID, match("ez nem azonosító", -1).reason());
    }

    /** Az összesítés számai a fenti esetek egy részhalmazán. */
    @Test
    void report() {
        MatchReport r = new MatchReport(matcher.matchAll(List.of(
                MethodRef.parse("p.Features.print(I)Ljava/lang/String;", null, -1),
                MethodRef.parse("p.Features.sum(int...):int", null, -1),
                MethodRef.parse("p.Features$1.compare()I", null, -1),
                MethodRef.parse("p.Features.print(I)Ljava/lang/String;", null, -1))), matcher.targetCount());
        assertEquals(4, r.queryCount());
        assertEquals(3, r.matchedCount());
        assertEquals(0.75, r.matchRate(), 1e-9);
        assertEquals(1, r.targetsMatchedMoreThanOnce());
        assertEquals(2, r.byLevel().get(MatchLevel.EXACT).intValue());
        assertEquals(1, r.byReasonAndHint().get(UnmatchedReason.CLASS_NOT_IN_GRAPH)
                .get(MethodFlag.ANONYMOUS_CLASS).intValue());
    }
}
