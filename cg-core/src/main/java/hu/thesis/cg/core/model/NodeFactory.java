package hu.thesis.cg.core.model;

import hu.thesis.cg.core.signature.MethodSignature;
import hu.thesis.cg.core.signature.SignatureStyle;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Csúcsok egységes létrehozása (gyár minta).
 *
 * <p>Két dolgot garantál minden buildernél:</p>
 * <ol>
 *   <li>a csúcs azonosítója a kért {@link SignatureStyle} szerint készül;</li>
 *   <li>a névből eldönthető jelzők ({@link MethodFlag#fromNames}) automatikusan rákerülnek.</li>
 * </ol>
 * <p>Így ugyanaz a metódus két különböző eszközből is ugyanazt az azonosítót és ugyanazokat a
 * névalapú jelzőket kapja, ami a gráfok összevetésének feltétele.</p>
 */
public final class NodeFactory {

    /** Az azonosítók stílusa. */
    private final SignatureStyle style;

    /**
     * Gyár létrehozása a megadott azonosítóstílussal.
     *
     * @param style a csúcsazonosítók stílusa; nem lehet {@code null}
     * @throws NullPointerException ha a {@code style} {@code null}
     */
    public NodeFactory(SignatureStyle style) {
        this.style = Objects.requireNonNull(style, "style");
    }

    /**
     * Az azonosítók stílusa.
     *
     * @return a gyár stílusa
     */
    public SignatureStyle style() {
        return style;
    }

    /**
     * Új csúcs létrehozása.
     *
     * @param signature  a metódus leírása
     * @param sourceFile a forrásfájl neve, vagy {@code null}, ha nem ismert
     * @param line       a metódus első sora, vagy {@code -1}, ha nem ismert
     * @param extraFlags az eszköztől kapott jelzők (statikus, könyvtári stb.); üres halmaz is lehet.
     *                   A névalapú jelzőket nem kell megadni, azokat a gyár hozzáadja
     * @return az új csúcs (még nincs a gráfban, a {@link CallGraph#addNode} veszi fel)
     */
    public MethodNode create(MethodSignature signature, String sourceFile, int line, Set<MethodFlag> extraFlags) {
        Set<MethodFlag> flags = EnumSet.noneOf(MethodFlag.class);
        flags.addAll(MethodFlag.fromNames(signature));
        flags.addAll(extraFlags);
        return new MethodNode(style.format(signature), signature, sourceFile, line, flags);
    }
}
