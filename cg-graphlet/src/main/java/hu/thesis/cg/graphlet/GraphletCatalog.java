package hu.thesis.cg.graphlet;

import hu.thesis.cg.core.io.Csv;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * A 2, 3 és 4 csúcsú, gyengén összefüggő, irányított grafletek és orbitjaik teljes katalógusa.
 *
 * <h2>Ábrázolás</h2>
 * <p>Egy {@code k} csúcsú irányított gráf (hurokél nélkül) egy {@code k·(k-1)} bites egész:
 * minden lehetséges {@code i → j} élnek egy bit felel meg ({@link #arcBit}). 4 csúcsra ez 12 bit, vagyis
 * 4096 lehetséges gráf. A katalógus mindet végignézi:</p>
 * <ol>
 *   <li>kihagyja a nem összefüggőket (az élek irányát figyelmen kívül hagyva, „gyengén”);</li>
 *   <li>mindegyikhez kiszámolja a <b>kanonikus alakot</b>: a csúcsok 24 átszámozása közül a legkisebb
 *       maszkot. Két gráf pontosan akkor izomorf, ha a kanonikus alakjuk azonos;</li>
 *   <li>a kanonikus alakok adják a graflet-típusokat, az automorfizmusaik pedig az orbitokat.</li>
 * </ol>
 *
 * <h2>Méretek</h2>
 * <table>
 *   <caption>A katalógus mérete</caption>
 *   <tr><th>Csúcs</th><th>Graflet</th><th>Orbit</th></tr>
 *   <tr><td>2</td><td>2</td><td>3</td></tr>
 *   <tr><td>3</td><td>13</td><td>30</td></tr>
 *   <tr><td>4</td><td>199</td><td>697</td></tr>
 * </table>
 * <p>A graflet-számok megegyeznek a gyengén összefüggő irányított gráfok ismert számával
 * (OEIS A003085: 1, 2, 13, 199, …); a {@code GraphletCatalogTest} ezt ellenőrzi.</p>
 *
 * <h2>Felhasználás a számlálásban</h2>
 * <p>A számláló egy talált csúcsnégyesből kiszámolja a maszkot (melyik élek léteznek a négy csúcs
 * között, a megtalálás sorrendjében), majd két táblázatos keresés adja a típust ({@link #graphletOf})
 * és mind a négy csúcs orbitját ({@link #orbitOf}). Ezek előre kiszámolt tömbök, így egy előfordulás
 * feldolgozása állandó idejű.</p>
 *
 * <p>Az osztály létrehozás után csak olvas, ezért több szálból is használható. A szabványos példányt a
 * {@link #standard()} adja.</p>
 */
public final class GraphletCatalog {

    /** A legkisebb támogatott méret. */
    public static final int MIN_SIZE = 2;
    /** A legnagyobb támogatott méret. */
    public static final int MAX_SIZE = 4;

    /** A szabványos (2–4 csúcsú) katalógus, első használatkor épül fel. */
    private static volatile GraphletCatalog standard;

    /** Az összes graflet, globális azonosító szerint. */
    private final List<Graphlet> graphlets = new ArrayList<>();
    /** Az összes orbit, globális azonosító szerint. */
    private final List<Orbit> orbits = new ArrayList<>();
    /** Méretenként: maszk → globális graflet-azonosító ({@code -1}: nem összefüggő). */
    private final int[][] graphletByMask = new int[MAX_SIZE + 1][];
    /** Méretenként: {@code maszk * méret + pozíció} → globális orbitazonosító ({@code -1}: nem összefüggő). */
    private final int[][] orbitByMaskPos = new int[MAX_SIZE + 1][];
    /** Méretenként az első graflet globális azonosítója és a darabszám. */
    private final int[][] graphletRange = new int[MAX_SIZE + 1][2];
    /** Méretenként az első orbit globális azonosítója és a darabszám. */
    private final int[][] orbitRange = new int[MAX_SIZE + 1][2];

    /** A katalógus felépítése mind a három méretre (néhány ezredmásodperc). */
    private GraphletCatalog() {
        for (int k = MIN_SIZE; k <= MAX_SIZE; k++) {
            build(k);
        }
    }

    /**
     * A szabványos, 2–4 csúcsú katalógus (egyke, szálbiztosan, lustán felépítve).
     *
     * @return a katalógus
     */
    public static GraphletCatalog standard() {
        GraphletCatalog c = standard;
        if (c == null) {
            synchronized (GraphletCatalog.class) {
                c = standard;
                if (c == null) {
                    standard = c = new GraphletCatalog();
                }
            }
        }
        return c;
    }

    // ---- Maszkok -----------------------------------------------------------------------------

    /**
     * Az {@code from → to} él bitjének sorszáma egy {@code size} csúcsú maszkban.
     *
     * <p>Az élek sorrendje: a kiinduló csúcs szerint, azon belül a célcsúcs szerint, a hurokél kihagyásával.
     * 4 csúcsra: {@code 0>1=0, 0>2=1, 0>3=2, 1>0=3, 1>2=4, …, 3>2=11}.</p>
     *
     * @param size a csúcsok száma
     * @param from a kiinduló csúcs ({@code 0 … size-1})
     * @param to   a célcsúcs ({@code 0 … size-1}, nem azonos a {@code from}-mal)
     * @return a bit sorszáma ({@code 0 … size·(size-1)-1})
     */
    public static int arcBit(int size, int from, int to) {
        return from * (size - 1) + (to < from ? to : to - 1);
    }

    /**
     * Van-e {@code from → to} él a maszkban.
     *
     * @param size a csúcsok száma
     * @param mask az élbitmaszk
     * @param from a kiinduló csúcs
     * @param to   a célcsúcs
     * @return {@code true}, ha a bit be van állítva
     */
    public static boolean hasArc(int size, int mask, int from, int to) {
        return (mask >>> arcBit(size, from, to) & 1) != 0;
    }

    /**
     * A maszk átszámozása: az {@code i → j} élből {@code perm[i] → perm[j]} él lesz.
     *
     * @param size a csúcsok száma
     * @param mask az élbitmaszk
     * @param perm permutáció: régi csúcs → új csúcs
     * @return az átszámozott maszk
     */
    public static int permute(int size, int mask, int[] perm) {
        int out = 0;
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                if (i != j && hasArc(size, mask, i, j)) {
                    out |= 1 << arcBit(size, perm[i], perm[j]);
                }
            }
        }
        return out;
    }

    /**
     * Gyengén összefüggő-e a gráf (az élek irányát figyelmen kívül hagyva).
     *
     * @param size a csúcsok száma
     * @param mask az élbitmaszk
     * @return {@code true}, ha a 0-s csúcsból minden csúcs elérhető irányítatlan éleken
     */
    public static boolean weaklyConnected(int size, int mask) {
        int seen = 1;
        int frontier = 1;
        while (frontier != 0) {
            int next = 0;
            for (int i = 0; i < size; i++) {
                if ((frontier >>> i & 1) == 0) {
                    continue;
                }
                for (int j = 0; j < size; j++) {
                    if (i != j && (seen >>> j & 1) == 0 && (hasArc(size, mask, i, j) || hasArc(size, mask, j, i))) {
                        next |= 1 << j;
                    }
                }
            }
            seen |= next;
            frontier = next;
        }
        return seen == (1 << size) - 1;
    }

    // ---- Felépítés ---------------------------------------------------------------------------

    /**
     * Egy méret graflet-típusainak, orbitjainak és keresőtábláinak felépítése.
     *
     * @param k a méret
     */
    private void build(int k) {
        int masks = 1 << (k * (k - 1));
        List<int[]> perms = permutations(k);
        int[] canonOf = new int[masks];
        int[][] permToCanon = new int[masks][];
        TreeSet<Integer> canonicals = new TreeSet<>();
        for (int m = 0; m < masks; m++) {
            canonOf[m] = -1;
            if (!weaklyConnected(k, m)) {
                continue;
            }
            int best = Integer.MAX_VALUE;
            int[] bestPerm = null;
            for (int[] p : perms) {
                int pm = permute(k, m, p);
                if (pm < best) {
                    best = pm;
                    bestPerm = p;
                }
            }
            canonOf[m] = best;
            permToCanon[m] = bestPerm;
            canonicals.add(best);
        }

        // Rendezés: élszám, majd kanonikus maszk szerint (olvashatóbb sorrend: ritkától a sűrűig)
        List<Integer> ordered = new ArrayList<>(canonicals);
        ordered.sort((a, b) -> Integer.bitCount(a) != Integer.bitCount(b)
                ? Integer.compare(Integer.bitCount(a), Integer.bitCount(b)) : Integer.compare(a, b));

        int firstGraphlet = graphlets.size();
        int firstOrbit = orbits.size();
        int[] globalIdOfCanon = new int[masks];
        int[][] orbitOfCanonPos = new int[masks][];
        for (int idx = 0; idx < ordered.size(); idx++) {
            int c = ordered.get(idx);
            int gid = graphlets.size();
            globalIdOfCanon[c] = gid;
            // Automorfizmusok → orbitosztályok
            int[] cls = new int[k];
            Arrays.fill(cls, -1);
            List<Integer> orbitIdsByPos = new ArrayList<>(Collections.nCopies(k, -1));
            int local = 0;
            for (int v = 0; v < k; v++) {
                if (cls[v] >= 0) {
                    continue;
                }
                int orbitId = orbits.size();
                for (int[] p : perms) {
                    if (permute(k, c, p) == c) {
                        cls[p[v]] = local;
                        orbitIdsByPos.set(p[v], orbitId);
                    }
                }
                int out = 0;
                int in = 0;
                for (int u = 0; u < k; u++) {
                    if (u != v) {
                        out += hasArc(k, c, v, u) ? 1 : 0;
                        in += hasArc(k, c, u, v) ? 1 : 0;
                    }
                }
                orbits.add(new Orbit(orbitId, gid, k, local, v, out, in));
                local++;
            }
            orbitOfCanonPos[c] = orbitIdsByPos.stream().mapToInt(Integer::intValue).toArray();
            graphlets.add(new Graphlet(gid, k, idx, c, orbitIdsByPos));
        }

        int[] gByMask = new int[masks];
        int[] oByMaskPos = new int[masks * k];
        for (int m = 0; m < masks; m++) {
            if (canonOf[m] < 0) {
                gByMask[m] = -1;
                Arrays.fill(oByMaskPos, m * k, m * k + k, -1);
                continue;
            }
            gByMask[m] = globalIdOfCanon[canonOf[m]];
            int[] p = permToCanon[m];
            for (int pos = 0; pos < k; pos++) {
                // A maszk "pos" csúcsa a kanonikus alakban a p[pos] csúcs
                oByMaskPos[m * k + pos] = orbitOfCanonPos[canonOf[m]][p[pos]];
            }
        }
        graphletByMask[k] = gByMask;
        orbitByMaskPos[k] = oByMaskPos;
        graphletRange[k] = new int[]{firstGraphlet, graphlets.size() - firstGraphlet};
        orbitRange[k] = new int[]{firstOrbit, orbits.size() - firstOrbit};
    }

    /**
     * A {@code 0 … k-1} számok összes permutációja (4 csúcsra 24).
     *
     * @param k az elemek száma
     * @return a permutációk lexikografikus sorrendben
     */
    private static List<int[]> permutations(int k) {
        List<int[]> out = new ArrayList<>();
        permute(new int[k], new boolean[k], 0, out);
        return out;
    }

    /**
     * Rekurzív segéd a {@link #permutations}-hoz.
     *
     * @param cur  az épülő permutáció
     * @param used a már felhasznált elemek
     * @param pos  a kitöltendő pozíció
     * @param out  ide kerülnek a kész permutációk
     */
    private static void permute(int[] cur, boolean[] used, int pos, List<int[]> out) {
        if (pos == cur.length) {
            out.add(cur.clone());
            return;
        }
        for (int v = 0; v < cur.length; v++) {
            if (!used[v]) {
                used[v] = true;
                cur[pos] = v;
                permute(cur, used, pos + 1, out);
                used[v] = false;
            }
        }
    }

    // ---- Lekérdezés --------------------------------------------------------------------------

    /**
     * Egy maszk graflet-típusa.
     *
     * @param size a csúcsok száma ({@value #MIN_SIZE}–{@value #MAX_SIZE})
     * @param mask az élbitmaszk a megtalálás sorrendjében
     * @return a globális graflet-azonosító, vagy {@code -1}, ha a gráf nem összefüggő
     */
    public int graphletOf(int size, int mask) {
        return graphletByMask[size][mask];
    }

    /**
     * Egy maszk adott pozíciójú csúcsának orbitja.
     *
     * @param size     a csúcsok száma
     * @param mask     az élbitmaszk a megtalálás sorrendjében
     * @param position a csúcs pozíciója a maszkban ({@code 0 … size-1})
     * @return a globális orbitazonosító, vagy {@code -1}, ha a gráf nem összefüggő
     */
    public int orbitOf(int size, int mask, int position) {
        return orbitByMaskPos[size][mask * size + position];
    }

    /**
     * Az összes graflet.
     *
     * @return módosíthatatlan lista, globális azonosító szerint
     */
    public List<Graphlet> graphlets() {
        return Collections.unmodifiableList(graphlets);
    }

    /**
     * Egy méret grafletjei.
     *
     * @param size a csúcsok száma
     * @return módosíthatatlan részlista
     */
    public List<Graphlet> graphlets(int size) {
        int[] r = graphletRange[size];
        return Collections.unmodifiableList(graphlets.subList(r[0], r[0] + r[1]));
    }

    /**
     * Az összes orbit.
     *
     * @return módosíthatatlan lista, globális azonosító szerint
     */
    public List<Orbit> orbits() {
        return Collections.unmodifiableList(orbits);
    }

    /**
     * Egy méret orbitjai.
     *
     * @param size a csúcsok száma
     * @return módosíthatatlan részlista
     */
    public List<Orbit> orbits(int size) {
        int[] r = orbitRange[size];
        return Collections.unmodifiableList(orbits.subList(r[0], r[0] + r[1]));
    }

    /**
     * Graflet azonosító szerint.
     *
     * @param id a globális azonosító
     * @return a graflet
     */
    public Graphlet graphlet(int id) {
        return graphlets.get(id);
    }

    /**
     * Orbit azonosító szerint.
     *
     * @param id a globális azonosító
     * @return az orbit
     */
    public Orbit orbit(int id) {
        return orbits.get(id);
    }

    /**
     * Egy orbit kódja (a graflet kódjával együtt).
     *
     * @param orbitId a globális orbitazonosító
     * @return például {@code G4.017#1}
     */
    public String orbitCode(int orbitId) {
        Orbit o = orbits.get(orbitId);
        return o.code(graphlets.get(o.graphletId()));
    }

    // ---- Kiírás ------------------------------------------------------------------------------

    /**
     * A katalógus kiírása két CSV-fájlba, a dolgozathoz és a Python-elemzéshez.
     *
     * <ul>
     *   <li>{@code graphlets.csv}: {@code id,code,size,arc_count,mutual_pairs,arcs,orbits}
     *       (az élek és az orbitok {@code ;}-vel elválasztva, az orbitok a kanonikus csúcssorrendben);</li>
     *   <li>{@code orbits.csv}: {@code id,code,graphlet_id,graphlet_code,size,position,out_degree,in_degree}.</li>
     * </ul>
     *
     * @param dir a célkönyvtár; ha nem létezik, létrejön
     * @throws IOException írási hiba esetén
     */
    public void writeCsv(Path dir) throws IOException {
        Files.createDirectories(dir);
        try (BufferedWriter w = Files.newBufferedWriter(dir.resolve("graphlets.csv"), StandardCharsets.UTF_8)) {
            w.write("id,code,size,arc_count,mutual_pairs,arcs,orbits");
            w.newLine();
            for (Graphlet g : graphlets) {
                w.write(Csv.row(g.id(), g.code(), g.size(), g.arcCount(), g.mutualPairs(), String.join(";", g.arcs()),
                        g.orbits().stream().map(String::valueOf).collect(Collectors.joining(";"))));
                w.newLine();
            }
        }
        try (BufferedWriter w = Files.newBufferedWriter(dir.resolve("orbits.csv"), StandardCharsets.UTF_8)) {
            w.write("id,code,graphlet_id,graphlet_code,size,position,out_degree,in_degree");
            w.newLine();
            for (Orbit o : orbits) {
                Graphlet g = graphlets.get(o.graphletId());
                w.write(Csv.row(o.id(), o.code(g), g.id(), g.code(), o.size(), o.representative(), o.outDegree(),
                        o.inDegree()));
                w.newLine();
            }
        }
    }
}
