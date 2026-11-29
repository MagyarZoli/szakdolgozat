package hu.thesis.cg.core.match;

/**
 * Miért nem sikerült egy metódust párosítani. A sorrend a vizsgálat sorrendje: az első teljesülő ok
 * kerül a kimenetbe.
 */
public enum UnmatchedReason {
    /**
     * Az azonosító egyik támogatott stílus szerint sem értelmezhető, és szövegesen sem egyezik.
     */
    UNPARSABLE_ID,
    /**
     * Az osztály nincs a gráfban. Tipikus okok: tesztkód, generált kód, a bájtkódból hiányzó
     * (nem lefordított) osztály, eltérő anonim- vagy lokálisosztály-számozás.
     */
    CLASS_NOT_IN_GRAPH,
    /**
     * Az osztály megvan, de ilyen nevű metódus nincs. Tipikus okok: a fordító által
     * eltüntetett vagy átnevezett elem (lambdatörzs, inicializáló blokk), eltérő név.
     */
    METHOD_NOT_IN_GRAPH,
    /**
     * Az osztály és a név megvan, de egyik szinten sem egyezik a paraméterlista.
     */
    SIGNATURE_MISMATCH,
    /**
     * Valamelyik szinten több jelölt is van, és a sorinformáció sem dönt köztük.
     */
    AMBIGUOUS
}
