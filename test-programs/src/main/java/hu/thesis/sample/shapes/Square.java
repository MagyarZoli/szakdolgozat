package hu.thesis.sample.shapes;

/** Négyzet: példányosított altípus, amely a {@code name()} metódust is felüldefiniálja. */
public class Square extends AbstractShape {

    /** Oldalhossz. */
    private final double a;

    /**
     * Négyzet létrehozása.
     *
     * @param a az oldalhossz
     */
    public Square(double a) {
        this.a = a;
    }

    @Override
    public double area() {
        return a * a;
    }

    /**
     * Felüldefiniálja az ős {@code name()} metódusát: CHA-nál a {@code Shape.name()} hívásnak
     * ez is célpontja. A szöveg-összefűzés Java 9+ alatt {@code invokedynamic}.
     *
     * @return például {@code Square(2.0)}
     */
    @Override
    public String name() {
        return "Square(" + a + ")";
    }
}
