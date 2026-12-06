package hu.thesis.sample.shapes;

/**
 * Soha nem példányosított altípus. Deklarált típus szerinti feloldásnál nem kap élt,
 * CHA-nál igen (az RTA kiszűrné). Ezen látszik legtisztábban a stratégiák különbsége.
 */
public class Triangle extends AbstractShape {

    /** Alap. */
    private final double b;
    /** Magasság. */
    private final double h;

    /**
     * Háromszög létrehozása (a programban sosem hívódik meg).
     *
     * @param b az alap
     * @param h a magasság
     */
    public Triangle(double b, double h) {
        this.b = b;
        this.h = h;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Várt befok: deklarált típusnál 0, CHA-nál ≥ 1 ({@code Main.area} és {@code Shape.describe}).</p>
     */
    @Override
    public double area() {
        return b * h / 2;
    }
}
