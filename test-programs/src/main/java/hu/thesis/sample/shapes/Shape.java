package hu.thesis.sample.shapes;

/**
 * Polimorfizmus: interfész alapértelmezett metódussal.
 *
 * <p>Öröklési hierarchia: {@code Shape} ← {@link AbstractShape} ← {@link Circle}, {@link Square},
 * {@link Triangle}. A {@code Shape.area()} hívásnál a stratégiák célpontjai eltérnek
 * (lásd {@code test-programs/EXPECTED.md}).</p>
 */
public interface Shape {

    /**
     * A síkidom területe. Absztrakt: deklarált típus szerinti feloldásnál ez a (törzs nélküli) cél,
     * CHA-nál a három implementáció.
     *
     * @return a terület
     */
    double area();

    /**
     * A síkidom neve. Az {@link AbstractShape} és a {@link Square} implementálja.
     *
     * @return a név
     */
    String name();

    /**
     * Interfész default metódus, amely két absztrakt metódust hív ({@code invokeinterface}).
     *
     * @return név és terület egy szövegben
     */
    default String describe() {
        return name() + " area=" + area();
    }
}
