package hu.thesis.cg.core.signature;

import java.util.List;
import java.util.Objects;

/**
 * Egy metódus eszközfüggetlen, szerkezetes leírása.
 *
 * <p>Minden típusnév <b>Java-forrás alakban</b> szerepel, a bájtkód szerinti (típustörölt) formában:</p>
 * <ul>
 *   <li>primitívek: {@code int}, {@code boolean}, …, {@code void};</li>
 *   <li>referenciatípusok teljes névvel: {@code java.lang.String};</li>
 *   <li>tömbök {@code []} utótaggal: {@code int[][]};</li>
 *   <li>belső osztályok {@code $} elválasztóval: {@code pkg.Outer$Inner};</li>
 *   <li>generikus típusparaméter helyett a törölt típus: {@code java.lang.Object}.</li>
 * </ul>
 *
 * <p>A szöveges azonosítót nem ez az osztály készíti, hanem a {@link SignatureStyle}, így a
 * kiírási alak a modell módosítása nélkül cserélhető.</p>
 *
 * <p>Az osztály immutable (Java {@code record}): az {@code equals} és a {@code hashCode} az összes
 * mezőn alapul, ezért két eszköz azonos metódusa azonos {@code MethodSignature}-t ad.</p>
 *
 * @param className      a deklaráló osztály teljes neve, belső osztálynál {@code $}-ral
 *                       (például {@code hu.thesis.sample.features.Features$Box}); nem lehet {@code null}
 * @param methodName     a metódus neve; konstruktornál {@link #CONSTRUCTOR_NAME},
 *                       statikus inicializálónál {@link #STATIC_INIT_NAME}; nem lehet {@code null}
 * @param parameterTypes a paramétertípusok sorrendben, Java-forrás alakban; üres lista, ha nincs
 *                       paraméter. A konstruktor másolatot készít, így később nem módosítható
 * @param returnType     a visszatérési típus Java-forrás alakban (konstruktornál is {@code void});
 *                       nem lehet {@code null}
 */
public record MethodSignature(String className, String methodName, List<String> parameterTypes, String returnType) {

    /** A konstruktorok bájtkód szerinti neve. */
    public static final String CONSTRUCTOR_NAME = "<init>";

    /** A statikus inicializáló blokk ({@code static { ... }}) bájtkód szerinti neve. */
    public static final String STATIC_INIT_NAME = "<clinit>";

    /**
     * Kompakt konstruktor: ellenőrzi a kötelező mezőket, és a paraméterlistát módosíthatatlan
     * másolatra cseréli.
     *
     * @throws NullPointerException ha a {@code className}, a {@code methodName}, a {@code returnType}
     *                              vagy a {@code parameterTypes} {@code null}, illetve ha a lista
     *                              {@code null} elemet tartalmaz
     */
    public MethodSignature {
        Objects.requireNonNull(className, "className");
        Objects.requireNonNull(methodName, "methodName");
        Objects.requireNonNull(returnType, "returnType");
        parameterTypes = List.copyOf(parameterTypes);
    }

    /**
     * A csomag neve.
     *
     * @return a {@code className} utolsó pont előtti része, például {@code hu.thesis.sample};
     *         üres szöveg, ha az osztály az alapértelmezett (névtelen) csomagban van
     */
    public String packageName() {
        int dot = className.lastIndexOf('.');
        return dot < 0 ? "" : className.substring(0, dot);
    }

    /**
     * Az osztály neve csomag nélkül.
     *
     * @return például {@code Features$Box}; belső osztálynál a {@code $} megmarad, hogy a név egyértelmű legyen
     */
    public String simpleClassName() {
        return className.substring(className.lastIndexOf('.') + 1);
    }

    /**
     * Konstruktor-e a metódus.
     *
     * @return {@code true}, ha a név {@link #CONSTRUCTOR_NAME}
     */
    public boolean isConstructor() {
        return CONSTRUCTOR_NAME.equals(methodName);
    }

    /**
     * Statikus inicializáló-e a metódus.
     *
     * @return {@code true}, ha a név {@link #STATIC_INIT_NAME}
     */
    public boolean isStaticInitializer() {
        return STATIC_INIT_NAME.equals(methodName);
    }

    /**
     * Szöveges alak naplózáshoz és hibakereséshez, a kanonikus stílusban.
     *
     * @return {@code SignatureStyle.DEFAULT.format(this)}
     */
    @Override
    public String toString() {
        return SignatureStyle.DEFAULT.format(this);
    }
}
