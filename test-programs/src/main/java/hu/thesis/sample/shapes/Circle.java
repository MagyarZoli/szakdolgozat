package hu.thesis.sample.shapes;

/** Kör: a {@code Main}-ben példányosított altípus. */
public class Circle extends AbstractShape {

    /** Sugár. */
    private final double r;

    /**
     * Kör létrehozása.
     *
     * @param r a sugár
     */
    public Circle(double r) {
        this.r = r;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Mezőhozzáférés a {@code Math.PI} statikus konstansra: ez fordítási idejű konstans,
     * nem keletkezik hívás.</p>
     */
    @Override
    public double area() {
        return Math.PI * r * r;
    }
}
