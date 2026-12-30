package hu.thesis.cg.graphlet;

import java.util.ArrayList;
import java.util.List;

/**
 * Egy graflet-típus a katalógusban: egy kis, gyengén összefüggő, irányított gráf izomorfia-osztálya.
 *
 * <p>A típust a <b>kanonikus maszkja</b> azonosítja: a csúcsok összes átszámozása közül az, amelyiknél
 * az élek bitmaszkja a legkisebb (lásd {@link GraphletCatalog#permute}). A kanonikus alakban a csúcsok
 * {@code 0 … size-1} sorszámúak, ezekre hivatkoznak az orbitok.</p>
 *
 * @param id            globális sorszám a katalógusban (méret szerint növekvő, azon belül {@code index} szerint)
 * @param size          a csúcsok száma (2, 3 vagy 4)
 * @param index         sorszám az azonos méretű típusok között: él szám, majd kanonikus maszk szerint rendezve
 * @param canonicalMask a kanonikus alak élbitmaszkja ({@link GraphletCatalog#arcBit})
 * @param orbits        a kanonikus alak minden csúcsához ({@code 0 … size-1}) a globális orbitazonosító;
 *                      azonos szerepű csúcsoknál azonos
 */
public record Graphlet(int id, int size, int index, int canonicalMask, List<Integer> orbits) {

    /**
     * Kompakt konstruktor: az orbitlistát módosíthatatlan másolatra cseréli.
     *
     * @throws IllegalArgumentException ha az orbitlista hossza nem egyezik a mérettel
     */
    public Graphlet {
        orbits = List.copyOf(orbits);
        if (orbits.size() != size) {
            throw new IllegalArgumentException("Az orbitlista hossza nem " + size + ": " + orbits);
        }
    }

    /**
     * Rövid, ember által olvasható kód a kimenetekhez.
     *
     * @return például {@code G4.017} (méret, pont, háromjegyű sorszám)
     */
    public String code() {
        return String.format("G%d.%03d", size, index);
    }

    /**
     * Az élek száma.
     *
     * @return az irányított élek száma a grafletben (oda-vissza él = 2)
     */
    public int arcCount() {
        return Integer.bitCount(canonicalMask);
    }

    /**
     * Az oda-vissza (kölcsönös) élpárok száma; a K2 szempontjából ezek a 2 hosszú körök.
     *
     * @return a kölcsönösen összekötött csúcspárok száma
     */
    public int mutualPairs() {
        int m = 0;
        for (int i = 0; i < size; i++) {
            for (int j = i + 1; j < size; j++) {
                if (GraphletCatalog.hasArc(size, canonicalMask, i, j) && GraphletCatalog.hasArc(size, canonicalMask, j, i)) {
                    m++;
                }
            }
        }
        return m;
    }

    /**
     * A kanonikus alak élei olvasható formában.
     *
     * @return például {@code ["0>1", "0>2", "1>2"]}
     */
    public List<String> arcs() {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                if (i != j && GraphletCatalog.hasArc(size, canonicalMask, i, j)) {
                    out.add(i + ">" + j);
                }
            }
        }
        return out;
    }
}
