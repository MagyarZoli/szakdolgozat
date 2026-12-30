package hu.thesis.cg.graphlet;

/**
 * Egy orbit: egy graflet-típuson belül az azonos szerepű csúcspozíciók osztálya.
 *
 * <p>Két csúcs akkor tartozik egy orbitba, ha a graflet valamelyik automorfizmusa (élmegőrző
 * átszámozása) egymásba viszi őket. Például a „hívó → három hívott” csillagban a középső csúcs egy
 * orbit, a három levél egy másik. Egy metódus graflet-jellemzője az, hogy hány előfordulásban áll
 * az egyes orbitokban.</p>
 *
 * @param id             globális sorszám (0-tól, a katalógus graflet-sorrendjében)
 * @param graphletId     a graflet globális azonosítója, amelyhez az orbit tartozik
 * @param size           a graflet mérete
 * @param localIndex     sorszám a grafleten belül (0-tól, a legkisebb képviselő pozíció szerint)
 * @param representative a legkisebb kanonikus csúcspozíció az orbitban
 * @param outDegree      a pozíció kifoka a grafleten belül
 * @param inDegree       a pozíció befoka a grafleten belül
 */
public record Orbit(int id, int graphletId, int size, int localIndex, int representative, int outDegree, int inDegree) {

    /**
     * Rövid kód a kimenetekhez a graflet kódjával.
     *
     * @param graphlet a graflet, amelyhez tartozik
     * @return például {@code G4.017#1}
     */
    public String code(Graphlet graphlet) {
        return graphlet.code() + "#" + localIndex;
    }
}
