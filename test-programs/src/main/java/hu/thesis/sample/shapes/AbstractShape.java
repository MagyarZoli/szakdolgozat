package hu.thesis.sample.shapes;

/**
 * Absztrakt ősosztály statikus és példányinicializálóval.
 *
 * <p>Bájtkódban: a {@code static { }} blokkból {@code <clinit>()V} lesz; a példányinicializáló
 * ({@code { }}) nem külön metódus, hanem a fordító minden konstruktor elejére bemásolja.
 * Forrás alapú eszköz ezt eltérően kezelheti.</p>
 */
public abstract class AbstractShape implements Shape {

    /** Hány síkidom jött létre (a példányinicializáló növeli). */
    static int created;

    // Statikus inicializáló → <clinit>
    static {
        created = 0;
    }

    // Példányinicializáló: a fordító minden konstruktorba bemásolja
    {
        created++;
    }

    /** Csak az alosztályok hívják ({@code super()}, {@code invokespecial}). */
    protected AbstractShape() {
    }

    /**
     * Alapértelmezett név az osztály nevéből; a {@link Square} felüldefiniálja.
     * A {@code getClass()} és {@code getSimpleName()} könyvtárhívások.
     *
     * @return az osztály egyszerű neve
     */
    @Override
    public String name() {
        return getClass().getSimpleName();
    }

    /**
     * Statikus metódus statikus mezőolvasással (az osztály inicializálását, így a
     * {@code <clinit>}-et is kiválthatja).
     *
     * @return a létrehozott síkidomok száma
     */
    public static int createdCount() {
        return created;
    }
}
