package hu.thesis.cg.core.match;

import hu.thesis.cg.core.api.InputKind;
import hu.thesis.cg.core.api.Scope;
import hu.thesis.cg.core.api.Strategy;
import hu.thesis.cg.core.model.CallEdge;
import hu.thesis.cg.core.model.CallGraph;
import hu.thesis.cg.core.model.CallKind;
import hu.thesis.cg.core.model.GraphMetadata;
import hu.thesis.cg.core.model.MethodNode;
import hu.thesis.cg.core.model.NodeFactory;
import hu.thesis.cg.core.signature.MethodSignature;
import hu.thesis.cg.core.signature.SignatureStyle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Két gráf összevetése a mintaprogram polimorf hívásán: A = deklarált típus (Java-stílusú
 * azonosítók, mint egy forrás alapú eszköznél), B = CHA (JVM-stílusú azonosítók).
 */
class GraphComparisonTest {

    /**
     * Üres gráf a megadott stílussal.
     */
    private static CallGraph graph(String tool, Strategy strategy, SignatureStyle style) {
        return new CallGraph(new GraphMetadata(tool, "1", strategy, InputKind.BYTECODE, "/x", Scope.WITH_LIBRARY,
                style, "sample", "1", Instant.parse("2026-11-27T12:00:00Z"), 0));
    }

    /**
     * Csúcs felvétele {@code double} visszatérési típussal.
     */
    private static MethodNode add(CallGraph g, String cls, String name, List<String> params) {
        return g.addNode(new NodeFactory(g.metadata().signatureStyle())
                .create(new MethodSignature(cls, name, params, "double"), null, -1, Set.of()));
    }

    /**
     * A: Main.area → Shape.area; B: Main.area → Circle.area, Square.area.
     * Várt: a csúcsok közül a Circle.area és a Square.area nincs A-ban; élek: 0 közös,
     * 1 csak A-ban, 2 csak B-ben (mindkettő párosítatlan végponttal).
     */
    @Test
    void polymorphicCall(@TempDir Path dir) throws Exception {
        CallGraph a = graph("osa", Strategy.DECLARED_TYPE, SignatureStyle.JAVA);
        MethodNode aMain = add(a, "s.Main", "area", List.of("s.Shape"));
        MethodNode aShape = add(a, "s.Shape", "area", List.of());
        MethodNode aCircle = add(a, "s.Circle", "area", List.of());
        a.addEdge(new CallEdge(aMain.id(), aShape.id(), CallKind.UNKNOWN, 5));

        CallGraph b = graph("soot", Strategy.CHA, SignatureStyle.JVM);
        MethodNode bMain = add(b, "s.Main", "area", List.of("s.Shape"));
        MethodNode bCircle = add(b, "s.Circle", "area", List.of());
        MethodNode bSquare = add(b, "s.Square", "area", List.of());
        b.addEdge(new CallEdge(bMain.id(), bCircle.id(), CallKind.INTERFACE, 5));
        b.addEdge(new CallEdge(bMain.id(), bSquare.id(), CallKind.INTERFACE, 5));
        b.addEdge(new CallEdge(bMain.id(), bSquare.id(), CallKind.INTERFACE, 6)); // második hívási hely

        GraphComparison cmp = new GraphComparison(a, b, MethodMatcher.DEFAULT_LINE_TOLERANCE);

        assertEquals(2, cmp.nodeReport().matchedCount());          // Main.area és Circle.area
        assertEquals(UnmatchedReason.CLASS_NOT_IN_GRAPH,
                cmp.nodeReport().outcomes().get(2).reason());               // Square nincs A-ban
        assertEquals(1, cmp.pairsACount());
        assertEquals(2, cmp.pairsBCount());                        // a két hívási hely egy pár
        assertEquals(0, cmp.commonCount());
        assertEquals(1, cmp.onlyACount());
        assertEquals(2, cmp.onlyBCount());
        assertEquals(1, cmp.onlyBUnmappedCount());                 // Main → Square
        assertEquals(0.0, cmp.edgeJaccard(), 1e-9);
        assertEquals(aCircle.id(), cmp.nodeReport().outcomes().get(1).target().id());

        cmp.write(dir);
        assertTrue(Files.readString(dir.resolve("compare-summary.json")).contains("\"edges.onlyB\": 2"));
        assertEquals(3, Files.readAllLines(dir.resolve("edges-only-b.csv")).size()); // fejléc + 2
    }
}
