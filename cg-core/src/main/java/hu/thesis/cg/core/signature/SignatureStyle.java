package hu.thesis.cg.core.signature;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A metódusazonosító szöveges stílusa: hogyan lesz egy {@link MethodSignature}-ből azonosító, és vissza.
 *
 * <p>Stratégia minta enummal: minden konstans maga valósítja meg a {@link #format} és a
 * {@link #parse} metódust. Új stílus felvételéhez elég egy új konstans; a hívó kód
 * (builderek, CSV-olvasó, CLI) nem változik.</p>
 *
 * <p>Minden stílusra teljesül a <b>visszaalakíthatóság</b>:
 * {@code style.parse(style.format(s)).equals(s)}. Ezt a {@code SignatureStyleTest} ellenőrzi.</p>
 */
public enum SignatureStyle {

    /**
     * Az OSA {@code LongName} stílusa: {@code osztály.név} + JVM-descriptor.
     *
     * <p>Példa: {@code hu.thesis.sample.Main.area(Lhu/thesis/sample/shapes/Shape;)D}</p>
     *
     * <p>Ez az alapértelmezett, mert a metódus szintű adathalmaz OSA-val készült, így a gráfcsúcsok
     * párosítása egyszerű szövegegyezésre vezethető vissza. A visszatérési típus is része, így
     * a forrásban nem, de a bájtkódban lehetséges, csak visszatérési típusban eltérő
     * (bridge) metódusok is megkülönböztethetők.</p>
     */
    JVM {
        @Override
        public String format(MethodSignature s) {
            return s.className() + "." + s.methodName()
                    + TypeNames.toMethodDescriptor(s.parameterTypes(), s.returnType());
        }

        @Override
        public MethodSignature parse(String text) {
            int paren = text.indexOf('(');
            if (paren < 0) {
                throw new IllegalArgumentException("Hiányzó '(' az azonosítóban: " + text);
            }
            String owner = text.substring(0, paren);
            int dot = lastMemberDot(owner);
            List<String> types = TypeNames.parseMethodDescriptor(text.substring(paren));
            return new MethodSignature(owner.substring(0, dot), owner.substring(dot + 1),
                    types.subList(1, types.size()), types.get(0));
        }
    },

    /**
     * Ember számára olvasható Java-forrás stílus, a visszatérési típus kettőspont után.
     *
     * <p>Példa: {@code hu.thesis.sample.Main.area(hu.thesis.sample.shapes.Shape):double}</p>
     *
     * <p>Az azonosító vesszőt tartalmazhat, ezért CSV-ben idézőjelbe kerül (ezt a
     * {@link hu.thesis.cg.core.io.Csv} automatikusan megteszi).</p>
     */
    JAVA {
        @Override
        public String format(MethodSignature s) {
            return s.className() + "." + s.methodName()
                    + "(" + String.join(",", s.parameterTypes()) + "):" + s.returnType();
        }

        /**
         * {@inheritDoc}
         *
         * <p>Ha a {@code :visszatérési_típus} rész hiányzik, {@code void}-ot feltételez.</p>
         */
        @Override
        public MethodSignature parse(String text) {
            int open = text.indexOf('(');
            int close = text.lastIndexOf(')');
            if (open < 0 || close < open) {
                throw new IllegalArgumentException("Hibás azonosító: " + text);
            }
            String owner = text.substring(0, open);
            int dot = lastMemberDot(owner);
            String inside = text.substring(open + 1, close).trim();
            List<String> params = inside.isEmpty()
                    ? List.of()
                    : new ArrayList<>(Arrays.stream(inside.split(",")).map(String::trim).toList());
            String ret = close + 1 < text.length() && text.charAt(close + 1) == ':'
                    ? text.substring(close + 2) : "void";
            return new MethodSignature(owner.substring(0, dot), owner.substring(dot + 1), params, ret);
        }
    };

    /** A projekt kanonikus stílusa; a CLI {@code --signature-style} kapcsolójának alapértéke is ez. */
    public static final SignatureStyle DEFAULT = JVM;

    /**
     * Azonosító készítése a metódusleírásból.
     *
     * @param signature a metódus leírása; nem lehet {@code null}
     * @return a stílus szerinti szöveges azonosító (ez lesz a gráfcsúcs {@code id}-ja)
     */
    public abstract String format(MethodSignature signature);

    /**
     * Azonosító visszaalakítása metódusleírássá (a {@link #format} fordítottja).
     *
     * @param text a stílus szerinti azonosító
     * @return a metódus leírása
     * @throws IllegalArgumentException ha a szöveg nem felel meg a stílusnak (például hiányzik a
     *                                  zárójel vagy az {@code osztály.metódus} pont)
     */
    public abstract MethodSignature parse(String text);

    /**
     * Az osztálynév és a metódusnév közötti pont megkeresése.
     *
     * <p>Az utolsó pontot keresi, ez {@code <init>} és {@code <clinit>} esetén is helyes, mert
     * ezekben nincs pont.</p>
     *
     * @param owner az azonosító zárójel előtti része, például {@code pkg.Cls.method}
     * @return a pont pozíciója
     * @throws IllegalArgumentException ha nincs pont, vagy az az elején / végén áll
     */
    private static int lastMemberDot(String owner) {
        int dot = owner.lastIndexOf('.');
        if (dot <= 0 || dot == owner.length() - 1) {
            throw new IllegalArgumentException("Nem található osztály.metódus alak: " + owner);
        }
        return dot;
    }
}
