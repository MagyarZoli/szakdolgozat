package hu.thesis.cg.core.model;

import hu.thesis.cg.core.signature.MethodSignature;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * A hívási gráf egy csúcsa, azaz egy metódus.
 *
 * <p>Két csúcs akkor azonos a gráfban, ha az {@code id}-juk megegyezik
 * (a {@link CallGraph#addNode(MethodNode)} ez alapján szűr). Közvetlen létrehozás helyett a
 * {@link NodeFactory}-t érdemes használni, mert az az azonosítót és a névalapú jelzőket egységesen
 * állítja be.</p>
 *
 * @param id         a csúcs egyedi azonosítója: a {@code signature} a választott
 *                   {@link hu.thesis.cg.core.signature.SignatureStyle} szerint formázva;
 *                   az élek erre hivatkoznak. Nem lehet {@code null}
 * @param signature  a metódus szerkezetes leírása; nem lehet {@code null}
 * @param sourceFile a forrásfájl neve útvonal nélkül (például {@code Main.java}),
 *                   vagy {@code null}, ha az eszköz nem adja meg
 * @param line       a metódus első sora a forrásban, vagy {@code -1}, ha nem ismert.
 *                   Bájtkódnál ez az első utasítás sora, nem a deklarációé
 * @param flags      nyelvi jelzők; a konstruktor másolatot készít (üres halmaz is lehet)
 */
public record MethodNode(String id, MethodSignature signature, String sourceFile, int line, Set<MethodFlag> flags) {

    /**
     * Kompakt konstruktor: ellenőrzi a kötelező mezőket, és a jelzőket saját {@link EnumSet}-be másolja.
     *
     * @throws NullPointerException ha az {@code id}, a {@code signature} vagy a {@code flags} {@code null}
     */
    public MethodNode {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(signature, "signature");
        flags = flags.isEmpty() ? EnumSet.noneOf(MethodFlag.class) : EnumSet.copyOf(flags);
    }

    /**
     * Rendelkezik-e a csúcs a megadott jelzővel.
     *
     * @param flag a vizsgált jelző
     * @return {@code true}, ha a jelző be van állítva
     */
    public boolean has(MethodFlag flag) {
        return flags.contains(flag);
    }

    /**
     * Az elemzett alkalmazás része-e a metódus.
     *
     * @return {@code true}, ha nincs {@link MethodFlag#LIBRARY} jelzője
     */
    public boolean isApplication() {
        return !flags.contains(MethodFlag.LIBRARY);
    }
}
