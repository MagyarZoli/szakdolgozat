package hu.thesis.cg.core.api;

/**
 * Gráfépítési stratégia: hogyan oldjuk fel a virtuális (polimorf) hívások célpontját.
 *
 * <p>A stratégiák pontosság és költség szerint növekvő sorrendben vannak. A dolgozat a
 * {@link #DECLARED_TYPE} és a {@link #CHA} összevetésére épül (K1); a másik kettő későbbi
 * bővítésre van fenntartva.</p>
 *
 * <p>Példa: {@code Shape s = ...; s.area();} ahol {@code Circle}, {@code Square} és
 * {@code Triangle} implementálja a {@code Shape}-et, de csak az első kettőt példányosítjuk.</p>
 */
public enum Strategy {
    /** Csak a deklarált (statikus) típus metódusára: {@code Shape.area()}. */
    DECLARED_TYPE("Deklarált típus szerinti feloldás"),
    /** Class Hierarchy Analysis: a deklarált típus minden altípusára: {@code Circle, Square, Triangle}. */
    CHA("Class Hierarchy Analysis"),
    /** Rapid Type Analysis: csak a példányosított altípusokra: {@code Circle, Square}. (Későbbi bővítés.) */
    RTA("Rapid Type Analysis"),
    /** Pointer-analízis: a változó által ténylegesen mutatott objektumok típusára. (Későbbi bővítés.) */
    POINTS_TO("Pointer-analízis");

    /** Emberi olvasásra szánt leírás. */
    private final String description;

    /**
     * Konstans létrehozása leírással.
     *
     * @param description emberi olvasásra szánt leírás
     */
    Strategy(String description) {
        this.description = description;
    }

    /**
     * Emberi olvasásra szánt leírás (például naplózáshoz).
     *
     * @return a stratégia rövid leírása
     */
    public String description() {
        return description;
    }
}
