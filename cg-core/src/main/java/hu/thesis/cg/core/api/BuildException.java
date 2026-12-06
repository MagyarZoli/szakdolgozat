package hu.thesis.cg.core.api;

/**
 * A gráfépítés várható, a felhasználó által javítható okból nem sikerült: hibás vagy hiányzó
 * bemenet, nem támogatott stratégia vagy bemenetfajta, hiányzó beállítás, a külső eszköz hibája.
 *
 * <p>Ellenőrzött kivétel, hogy a hívó (a CLI) kezelje: az üzenetét kiírja, és 1-es kóddal lép ki,
 * veremkiírás nélkül. Az üzenetnek ezért önmagában érthetőnek kell lennie, és lehetőleg
 * megmondania a javítás módját.</p>
 */
public class BuildException extends Exception {

    /** Szerializációs verzió (a {@link Exception} szerializálható). */
    private static final long serialVersionUID = 1L;

    /**
     * Kivétel csak üzenettel.
     *
     * @param message a felhasználónak szóló, önmagában érthető hibaüzenet
     */
    public BuildException(String message) {
        super(message);
    }

    /**
     * Kivétel üzenettel és az eredeti okkal.
     *
     * @param message a felhasználónak szóló hibaüzenet
     * @param cause   az eredeti kivétel (hibakereséshez)
     */
    public BuildException(String message, Throwable cause) {
        super(message, cause);
    }
}
