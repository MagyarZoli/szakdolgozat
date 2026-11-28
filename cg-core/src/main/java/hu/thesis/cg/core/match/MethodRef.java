package hu.thesis.cg.core.match;

import hu.thesis.cg.core.model.MethodFlag;
import hu.thesis.cg.core.model.MethodNode;
import hu.thesis.cg.core.signature.MethodSignature;

import java.util.Objects;

/**
 * Egy párosítandó metódus, forrástól függetlenül: lehet gráfcsúcs vagy az adathalmaz egy sora.
 */
public record MethodRef(String id, MethodSignature signature, String file, int line, boolean synthetic) {

    /**
     * Kompakt konstruktor: az azonosító kötelező, a fájlnévből levágja az útvonalat.
     *
     * @throws NullPointerException ha az {@code id} {@code null}
     */
    public MethodRef {
        Objects.requireNonNull(id, "id");
        file = fileName(file);
    }

    /**
     * Hivatkozás egy gráfcsúcsra.
     *
     * @param node a csúcs
     * @return a csúcs azonosítójával, leírásával, fájljával, sorával és szintetikus jelzőjével
     */
    public static MethodRef of(MethodNode node) {
        return new MethodRef(node.id(), node.signature(), node.sourceFile(), node.line(),
                node.has(MethodFlag.SYNTHETIC));
    }

    /**
     * Hivatkozás egy szöveges azonosítóra (például az adathalmaz egy sorára), engedékeny értelmezéssel.
     *
     * @param id   az azonosító tetszőleges támogatott alakban (lásd {@link IdParser})
     * @param file a forrásfájl (útvonallal is megadható), vagy {@code null}
     * @param line a sor, vagy {@code -1}
     * @return a hivatkozás; ha az azonosító nem értelmezhető, a {@code signature} {@code null}
     */
    public static MethodRef parse(String id, String file, int line) {
        return new MethodRef(id, IdParser.parse(id).orElse(null), file, line, false);
    }

    /**
     * Értelmezhető-e az azonosító.
     *
     * @return {@code true}, ha van {@link #signature()}
     */
    public boolean parsed() {
        return signature != null;
    }

    /**
     * Fájlnév kivágása egy Windows- vagy Unix-útvonalból.
     *
     * @param path az útvonal vagy {@code null}
     * @return a fájlnév, vagy {@code null}, ha a bemenet {@code null} vagy üres
     */
    private static String fileName(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return path.substring(slash + 1);
    }
}
