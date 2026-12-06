package hu.thesis.sample;

import hu.thesis.sample.features.Features;
import hu.thesis.sample.shapes.AbstractShape;
import hu.thesis.sample.shapes.Circle;
import hu.thesis.sample.shapes.Shape;
import hu.thesis.sample.shapes.Square;

import java.util.ArrayList;
import java.util.List;

/** A mintaprogram belépési pontja; minden vizsgált nyelvi elemet meghív. */
public final class Main {

    /** Nem példányosítható. */
    private Main() {
    }

    /**
     * Belépési pont: minden vizsgált nyelvi elemet meghív, és kiírja az eredményeket, így a
     * program futtatásával is ellenőrizhető, hogy a mintakód helyes.
     *
     * @param args nem használt
     */
    public static void main(String[] args) {
        List<Shape> shapes = List.of(new Circle(1), new Square(2));
        double total = 0;
        for (Shape s : shapes) {
            total += area(s);
            System.out.println(s.describe());
        }
        System.out.println("total=" + total + ", created=" + AbstractShape.createdCount());

        Features f = new Features();
        List<String> items = new ArrayList<>(List.of("ccc", "a", "bb"));
        f.anonymousAndInner(items);
        System.out.println(f.lambdas() + " " + f.generics() + " " + f.print(1) + " " + f.print("x")
                + " " + f.sum(1, 2, 3) + " " + f.enums() + " " + f.log());
    }

    /**
     * A kulcshívás: deklarált típus szerint csak Shape.area() a cél,
     * CHA szerint Circle, Square és Triangle area() metódusa is.
     *
     * @param s tetszőleges síkidom
     * @return a területe
     */
    static double area(Shape s) {
        return s.area();
    }
}
