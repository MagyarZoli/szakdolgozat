package hu.thesis.cg.core.match;

import hu.thesis.cg.core.io.Csv;
import hu.thesis.cg.core.io.FlatJson;
import hu.thesis.cg.core.model.CallEdge;
import hu.thesis.cg.core.model.CallGraph;
import hu.thesis.cg.core.model.MethodNode;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Két hívási gráf összevetése (például OSA – deklarált típus és Soot – CHA ugyanarra a projektverzióra).
 */
public final class GraphComparison {

    /** Elválasztó a párkulcsban; azonosítóban nem fordulhat elő. */
    private static final char SEP = '\u0000';

    /** A csúcspárosítás eredménye (lekérdezések: B csúcsai, célok: A csúcsai). */
    private final MatchReport nodeReport;
    /** Az A-gráf különböző (hívó, hívott) párjai. */
    private final Set<String> pairsA;
    /** A B-gráf párjainak száma (átírás előtt). */
    private final int pairsBCount;
    /** Közös párok (A azonosítóival). */
    private final Set<String> common = new LinkedHashSet<>();
    /** Csak A-ban lévő párok. */
    private final List<String[]> onlyA = new ArrayList<>();
    /** Csak B-ben lévő párok (B azonosítóival), és hogy a végpontjaik párosítottak-e. */
    private final List<String[]> onlyB = new ArrayList<>();
    /** A csak B-ben lévők közül azok, amelyeknek legalább egy végpontja nem kapott párt. */
    private int onlyBUnmapped;

    /**
     * Az összevetés elvégzése.
     */
    public GraphComparison(CallGraph a, CallGraph b, int lineTolerance) {
        MethodMatcher matcher = new MethodMatcher(a.nodes().stream().map(MethodRef::of).toList(), lineTolerance);
        List<MatchOutcome> outcomes = new ArrayList<>();
        Map<String, String> bToA = new HashMap<>();
        for (MethodNode n : b.nodes()) {
            MatchOutcome o = matcher.match(MethodRef.of(n));
            outcomes.add(o);
            if (o.matched()) {
                bToA.put(n.id(), o.target().id());
            }
        }
        this.nodeReport = new MatchReport(outcomes, matcher.targetCount());

        this.pairsA = pairs(a);
        Set<String> pairsB = pairs(b);
        this.pairsBCount = pairsB.size();

        Set<String> mappedB = new LinkedHashSet<>();
        for (String p : pairsB) {
            String[] st = split(p);
            String s = bToA.get(st[0]);
            String t = bToA.get(st[1]);
            if (s == null || t == null) {
                onlyB.add(new String[]{st[0], st[1], "false"});
                onlyBUnmapped++;
            } else {
                String key = s + SEP + t;
                mappedB.add(key);
                if (!pairsA.contains(key)) {
                    onlyB.add(new String[]{st[0], st[1], "true"});
                }
            }
        }
        for (String p : pairsA) {
            if (mappedB.contains(p)) {
                common.add(p);
            } else {
                onlyA.add(split(p));
            }
        }
    }

    /**
     * Egy gráf éleinek különböző (hívó, hívott) párjai.
     */
    private static Set<String> pairs(CallGraph g) {
        Set<String> s = new LinkedHashSet<>();
        for (CallEdge e : g.edges()) {
            s.add(e.sourceId() + SEP + e.targetId());
        }
        return s;
    }

    /**
     * Párkulcs szétbontása.
     */
    private static String[] split(String key) {
        int i = key.indexOf(SEP);
        return new String[]{key.substring(0, i), key.substring(i + 1)};
    }

    /**
     * A csúcspárosítás eredménye.
     */
    public MatchReport nodeReport() {
        return nodeReport;
    }

    /**
     * Az A-gráf párjainak száma.
     */
    public int pairsACount() {
        return pairsA.size();
    }

    /**
     * A B-gráf párjainak száma.
     */
    public int pairsBCount() {
        return pairsBCount;
    }

    /**
     * A közös párok száma.
     */
    public int commonCount() {
        return common.size();
    }

    /**
     * A csak A-ban lévő párok száma.
     */
    public int onlyACount() {
        return onlyA.size();
    }

    /**
     * A csak B-ben lévő párok száma (a párosítatlan végpontúakkal együtt).
     */
    public int onlyBCount() {
        return onlyB.size();
    }

    /**
     * A csak B-ben lévő párok közül a párosítatlan végpontúak száma.
     */
    public int onlyBUnmappedCount() {
        return onlyBUnmapped;
    }

    /**
     * Jaccard-hasonlóság a két élhalmaz között: közös / (A ∪ B).
     */
    public double edgeJaccard() {
        int union = common.size() + onlyA.size() + onlyB.size();
        return union == 0 ? 1 : (double) common.size() / union;
    }

    /**
     * Az összesítő mezők (a csúcspárosítás mezői {@code node.} előtaggal, majd az élek mezői).
     */
    public Map<String, Object> summary() {
        Map<String, Object> m = new LinkedHashMap<>();
        nodeReport.summary().forEach((k, v) -> m.put("node." + k, v));
        m.put("edges.pairsA", pairsACount());
        m.put("edges.pairsB", pairsBCount());
        m.put("edges.common", commonCount());
        m.put("edges.onlyA", onlyACount());
        m.put("edges.onlyB", onlyBCount());
        m.put("edges.onlyB.unmappedEndpoint", onlyBUnmappedCount());
        m.put("edges.jaccard", Math.round(edgeJaccard() * 10_000) / 10_000.0);
        return m;
    }

    /**
     * Kiírás a megadott könyvtárba.
     */
    public void write(Path dir) throws IOException {
        nodeReport.write(dir, "node-matches.csv", null, Map.of());
        Files.writeString(dir.resolve("compare-summary.json"), FlatJson.write(summary()), StandardCharsets.UTF_8);
        writePairs(dir.resolve("edges-only-a.csv"), "source,target", onlyA);
        writePairs(dir.resolve("edges-only-b.csv"), "source,target,endpoints_matched", onlyB);
    }

    /**
     * Párlista kiírása CSV-be.
     */
    private static void writePairs(Path file, String header, List<String[]> rows) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write(header);
            w.newLine();
            for (String[] r : rows) {
                w.write(Csv.row((Object[]) r));
                w.newLine();
            }
        }
    }

}
