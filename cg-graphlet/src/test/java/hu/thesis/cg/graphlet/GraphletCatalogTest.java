package hu.thesis.cg.graphlet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A graflet-katalógus tesztjei: a méretek egyeznek az irodalommal, és a kanonikus alak, valamint
 * az orbitok nem függnek a csúcsok számozásától.
 */
class GraphletCatalogTest {

    /** A vizsgált katalógus. */
    private final GraphletCatalog cat = GraphletCatalog.standard();

    /**
     * Graflet- és orbitszámok: 2 csúcs 2/3, 3 csúcs 13/30, 4 csúcs 199/697. A graflet-számok az
     * OEIS A003085 (gyengén összefüggő irányított gráfok) értékei.
     */
    @Test
    void sizesMatchLiterature() {
        assertEquals(2, cat.graphlets(2).size());
        assertEquals(13, cat.graphlets(3).size());
        assertEquals(199, cat.graphlets(4).size());
        assertEquals(3, cat.orbits(2).size());
        assertEquals(30, cat.orbits(3).size());
        assertEquals(697, cat.orbits(4).size());
    }

    /**
     * Átszámozásra invariáns: egy véletlen összefüggő maszk és véletlen permutáció esetén a típus
     * ugyanaz, és az {@code i} pozíció orbitja egyezik az átszámozott {@code perm[i]} pozícióéval.
     */
    @Test
    void invariantUnderRelabelling() {
        Random rnd = new Random(42);
        int k = 4;
        int checked = 0;
        while (checked < 2000) {
            int m = rnd.nextInt(1 << 12);
            if (cat.graphletOf(k, m) < 0) {
                continue;
            }
            int[] perm = shuffled(rnd, k);
            int pm = GraphletCatalog.permute(k, m, perm);
            assertEquals(cat.graphletOf(k, m), cat.graphletOf(k, pm));
            for (int i = 0; i < k; i++) {
                assertEquals(cat.orbitOf(k, m, i), cat.orbitOf(k, pm, perm[i]));
            }
            checked++;
        }
    }

    /**
     * Ismert alakok: a 2 csúcsú egyirányú élnek két orbitja van (hívó, hívott), az oda-vissza élnek egy;
     * a 4 csúcsú kifelé mutató csillag középpontja és levelei külön orbitban vannak, a levelek egy közösben.
     */
    @Test
    void knownShapes() {
        int ab = 1 << GraphletCatalog.arcBit(2, 0, 1);
        int ba = 1 << GraphletCatalog.arcBit(2, 1, 0);
        assertTrue(cat.orbitOf(2, ab, 0) != cat.orbitOf(2, ab, 1));
        assertEquals(cat.orbitOf(2, ab | ba, 0), cat.orbitOf(2, ab | ba, 1));

        int star = (1 << GraphletCatalog.arcBit(4, 0, 1)) | (1 << GraphletCatalog.arcBit(4, 0, 2))
                | (1 << GraphletCatalog.arcBit(4, 0, 3));
        int center = cat.orbitOf(4, star, 0);
        assertTrue(center != cat.orbitOf(4, star, 1));
        assertEquals(cat.orbitOf(4, star, 1), cat.orbitOf(4, star, 2));
        assertEquals(cat.orbitOf(4, star, 1), cat.orbitOf(4, star, 3));
        assertEquals(3, cat.orbit(center).outDegree());
    }

    /** A nem összefüggő maszk (két különálló él) nem graflet. */
    @Test
    void disconnectedIsRejected() {
        int twoEdges = (1 << GraphletCatalog.arcBit(4, 0, 1)) | (1 << GraphletCatalog.arcBit(4, 2, 3));
        assertEquals(-1, cat.graphletOf(4, twoEdges));
        assertEquals(-1, cat.orbitOf(4, twoEdges, 0));
    }

    /**
     * A kiírt katalógus sorszáma: fejléc + 214 graflet, illetve fejléc + 730 orbit.
     *
     * @param dir ideiglenes könyvtár (JUnit adja)
     * @throws Exception írási hiba
     */
    @Test
    void writesCsv(@TempDir Path dir) throws Exception {
        cat.writeCsv(dir);
        assertEquals(1 + 2 + 13 + 199, Files.readAllLines(dir.resolve("graphlets.csv")).size());
        assertEquals(1 + 3 + 30 + 697, Files.readAllLines(dir.resolve("orbits.csv")).size());
    }

    /**
     * Véletlen permutáció.
     *
     * @param rnd véletlenszám-generátor
     * @param k   az elemek száma
     * @return a {@code 0 … k-1} egy véletlen sorrendje
     */
    private static int[] shuffled(Random rnd, int k) {
        int[] p = new int[k];
        for (int i = 0; i < k; i++) {
            p[i] = i;
        }
        for (int i = k - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = p[i];
            p[i] = p[j];
            p[j] = t;
        }
        return p;
    }
}