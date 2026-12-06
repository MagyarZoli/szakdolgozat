package hu.thesis.cg.core.model;

import hu.thesis.cg.core.signature.MethodSignature;

import java.util.EnumSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A metódus nyelvi jellegét leíró jelzők.
 *
 * <p>A tématerv szerint a gráfok közötti különbségek egy része nem a gráfépítő algoritmusból,
 * hanem a nyelvi elemek (inicializálók, anonim és belső osztályok, lambdák, könyvtárhívások)
 * eltérő kezeléséből ered. Ezért minden csúcson rögzítjük ezeket, és a {@code stats} parancs
 * jelzőnként külön számolja őket.</p>
 *
 * <p>Kétféle forrásuk van:</p>
 * <ul>
 *   <li><b>névből eldönthető</b> jelzők: a {@link #fromNames(MethodSignature)} állítja be, minden
 *       eszköznél ugyanazzal a szabállyal (konstruktor, inicializáló, lambda, belső/anonim osztály);</li>
 *   <li><b>eszköztől kapott</b> jelzők: a builder adja meg, ha az eszköz tudja
 *       (statikus, absztrakt, szintetikus, könyvtári, phantom).</li>
 * </ul>
 */
public enum MethodFlag {
    /** Konstruktor ({@code <init>}). Névből. */
    CONSTRUCTOR,
    /** Statikus inicializáló ({@code <clinit>}). Névből. */
    STATIC_INIT,
    /** {@code static} módosítójú metódus. Eszköztől. */
    STATIC,
    /** Absztrakt vagy interfészmetódus törzs nélkül. Eszköztől. */
    ABSTRACT,
    /** A fordító által generált metódus (például bridge, enum {@code values()}). Eszköztől. */
    SYNTHETIC,
    /** Lambdatörzs vagy a lambdát megvalósító generált osztály metódusa. Névből. */
    LAMBDA,
    /** Anonim osztály metódusa (osztálynév végén {@code $<szám>}). Névből. */
    ANONYMOUS_CLASS,
    /** Beágyazott (belső, statikus beágyazott, anonim vagy lokális) osztály metódusa. Névből. */
    INNER_CLASS,
    /** Nem az elemzett alkalmazás része (JDK vagy külső könyvtár). Eszköztől. */
    LIBRARY,
    /** Az eszköz nem találta meg a definícióját (hiányzó classpath-elem). Eszköztől. */
    PHANTOM;

    /** Anonim osztály: a név utolsó {@code $} utáni része csak számjegy (például {@code Foo$1}). */
    private static final Pattern ANONYMOUS = Pattern.compile(".*\\$\\d+$");

    /**
     * A csak a metódus nevéből és osztályából eldönthető jelzők.
     *
     * <p>Minden builder ezt hívja (a {@link NodeFactory}-n keresztül), így ugyanaz a metódus
     * eszköztől függetlenül ugyanazokat a névalapú jelzőket kapja.</p>
     *
     * <p>Lambdafelismerés: a {@code javac} a lambdatörzset {@code lambda$<metódus>$<n>} nevű
     * metódusba fordítja a gazdaosztályban; a JVM futás közben {@code Foo$$Lambda} osztályt
     * generál; a Soot saját {@code Foo$lambda_...} osztályokat hoz létre.</p>
     *
     * @param s a metódus leírása
     * @return a talált jelzők (módosítható, új halmaz; üres, ha nincs ilyen jelző)
     */
    public static Set<MethodFlag> fromNames(MethodSignature s) {
        Set<MethodFlag> flags = EnumSet.noneOf(MethodFlag.class);
        if (s.isConstructor()) {
            flags.add(CONSTRUCTOR);
        }
        if (s.isStaticInitializer()) {
            flags.add(STATIC_INIT);
        }
        String cls = s.className();
        // javac: lambda$main$0 a gazdaosztályban; JVM: Foo$$Lambda; Soot: Foo$lambda_main_0__1
        if (s.methodName().startsWith("lambda$") || cls.contains("$$Lambda") || cls.contains("$lambda_")) {
            flags.add(LAMBDA);
        }
        if (cls.contains("$")) {
            flags.add(INNER_CLASS);
            if (ANONYMOUS.matcher(cls).matches()) {
                flags.add(ANONYMOUS_CLASS);
            }
        }
        return flags;
    }
}
