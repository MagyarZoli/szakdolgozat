package hu.thesis.sample.features;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Nyelvi elemek, amelyeket az eszközök eltérően kezelhetnek:
 * lambda, metódusreferencia, anonim, belső és statikus beágyazott osztály, generikus osztály,
 * túlterhelés, varargs, enum konstansspecifikus törzzsel, könyvtárhívások.
 *
 * <p>Minden metódus leírása megadja, mi a várt bájtkód-azonosító vagy eltérés; a teljes
 * táblázat a {@code test-programs/EXPECTED.md}-ben van.</p>
 */
public final class Features {

    /** Napló, amelybe a {@link Logger} ír (a belső osztály a külső példány mezőjét éri el). */
    private final List<String> log = new ArrayList<>();

    /** Létrehozás ({@code Features.<init>()V}). */
    public Features() {
    }

    /**
     * Generikus, statikus beágyazott osztály. A bájtkódban a típusparaméter {@code Object}-re
     * törlődik, így például a {@code map} azonosítója
     * {@code Features$Box.map(Ljava/util/function/Function;)Lhu/thesis/sample/features/Features$Box;}.
     *
     * @param <T> a tárolt érték típusa
     */
    public static final class Box<T> {

        /** A tárolt érték. */
        private final T value;

        /**
         * Doboz egy értékkel.
         *
         * @param value a tárolt érték
         */
        public Box(T value) {
            this.value = value;
        }

        /**
         * Generikus metódus: új dobozt ad az átalakított értékkel. A {@code f.apply} interfészhívás
         * ({@code Function.apply}), a tényleges célja egy lambda vagy metódusreferencia.
         *
         * @param f   az átalakító függvény
         * @param <R> az eredmény típusa
         * @return új doboz az átalakított értékkel
         */
        public <R> Box<R> map(Function<? super T, ? extends R> f) {
            return new Box<>(f.apply(value));
        }

        /**
         * A tárolt érték.
         *
         * @return az érték (bájtkódban {@code Object} visszatérési típussal)
         */
        public T get() {
            return value;
        }
    }

    /**
     * Nem statikus belső osztály. A konstruktora rejtett első paraméterként kapja a külső példányt:
     * bájtkódban {@code Features$Logger.<init>(Lhu/thesis/sample/features/Features;)V}, a forrásban
     * viszont paraméter nélküli. Ez párosítási eltérést okozhat a forrás és a bájtkód alapú eszköz között.
     */
    public final class Logger {

        /** Létrehozás a külső {@code Features} példányhoz kötve. */
        public Logger() {
        }

        /**
         * Üzenet hozzáadása a külső példány naplójához (könyvtárhívás: {@code List.add}).
         *
         * @param msg az üzenet
         */
        public void info(String msg) {
            log.add(msg);
        }
    }

    /**
     * Enum konstansspecifikus törzzsel: minden konstans egy anonim alosztály
     * ({@code Features$Operation$1}, {@code $2}). CHA-nál az {@code Operation.apply} hívás mindkét
     * konstans törzsére élt húz.
     */
    public enum Operation {
        /** Összeadás ({@code Features$Operation$1}). */
        ADD {
            @Override
            public int apply(int a, int b) {
                return a + b;
            }
        },
        /** Szorzás ({@code Features$Operation$2}). */
        MUL {
            @Override
            public int apply(int a, int b) {
                return a * b;
            }
        };

        /**
         * A művelet elvégzése.
         *
         * @param a első operandus
         * @param b második operandus
         * @return az eredmény
         */
        public abstract int apply(int a, int b);
    }

    /**
     * Lambda és metódusreferenciák.
     *
     * <ul>
     *   <li>{@code x -> helper(x) * 2}: a {@code javac} a törzset a
     *       {@code lambda$lambdas$0(Ljava/lang/Integer;)Ljava/lang/Integer;} metódusba teszi; a
     *       {@code helper} hívás innen indul, nem a {@code lambdas}-ból;</li>
     *   <li>{@code Features::helper}: statikus metódusreferencia, nincs külön lambdametódus;</li>
     *   <li>{@code this::toString}: példány-metódusreferencia.</li>
     * </ul>
     * <p>A létrehozás mindhárom esetben {@code invokedynamic}; hogy az eszköz húz-e élt a
     * célmetódusokra, az eszközönként eltér.</p>
     *
     * @return a három függvény eredményének összege (a viselkedés ellenőrzéséhez)
     */
    public int lambdas() {
        // Lambda: javac lambda$lambdas$0 metódust generál, a hívás invokedynamic
        Function<Integer, Integer> twice = x -> helper(x) * 2;
        // Metódusreferencia statikus metódusra
        Function<Integer, Integer> ref = Features::helper;
        Supplier<String> sup = this::toString;
        return twice.apply(3) + ref.apply(4) + sup.get().length();
    }

    /**
     * Statikus segédmetódus; csak lambdából és metódusreferenciából hívódik.
     *
     * @param x bemenet
     * @return {@code x + 1}
     */
    static int helper(int x) {
        return x + 1;
    }

    /**
     * Anonim és belső osztály.
     *
     * <p>Az anonim {@code Comparator} ({@code Features$1}) {@code compare} metódusát csak a JDK
     * {@code List.sort} hívja; mivel a könyvtáron belüli hívásokat nem követjük, ez a csúcs
     * befok nélküli lesz.</p>
     *
     * @param items a rendezendő lista (helyben módosul)
     */
    public void anonymousAndInner(List<String> items) {
        // Anonim osztály: Features$1
        items.sort(new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Integer.compare(a.length(), b.length());
            }
        });
        new Logger().info("sorted " + items.size());
    }

    /**
     * Generikus osztály használata láncolt {@code map} hívásokkal, metódusreferenciával és lambdával.
     *
     * @return {@code "30"}
     */
    public String generics() {
        return new Box<>("abc").map(String::length).map(n -> n * 10).get().toString();
    }

    /**
     * Túlterhelés, első változat: azonos név, eltérő paramétertípus, külön csúcs kell legyen
     * ({@code print(I)Ljava/lang/String;}).
     *
     * @param x egész
     * @return {@code "int:" + x}
     */
    public String print(int x) {
        return "int:" + x;
    }

    /**
     * Túlterhelés, második változat ({@code print(Ljava/lang/String;)Ljava/lang/String;}).
     *
     * @param s szöveg
     * @return {@code "str:" + s}
     */
    public String print(String s) {
        return "str:" + s;
    }

    /**
     * Varargs: a bájtkódban {@code int[]} paraméter ({@code sum([I)I}); a forrás alapú eszköz
     * {@code int...} alakot is adhat.
     *
     * @param values tetszőleges számú egész
     * @return az összegük
     */
    public int sum(int... values) {
        int s = 0;
        for (int v : values) {
            s += v;
        }
        return s;
    }

    /**
     * Enum konstansspecifikus törzsek polimorf hívása, valamint a generált (szintetikus)
     * {@code Operation.values()} hívása.
     *
     * @return {@code (2+3) + (2*3) = 11}
     */
    public int enums() {
        int r = 0;
        for (Operation op : Operation.values()) {
            r += op.apply(2, 3);
        }
        return r;
    }

    /**
     * A napló.
     *
     * @return a {@link Logger} által írt üzenetek (élő lista)
     */
    public List<String> log() {
        return log;
    }
}
