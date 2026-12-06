package hu.thesis.cg.core.model;

import hu.thesis.cg.core.api.InputKind;
import hu.thesis.cg.core.api.Scope;
import hu.thesis.cg.core.api.Strategy;
import hu.thesis.cg.core.signature.SignatureStyle;

import java.time.Instant;

/**
 * A gráf előállításának körülményei.
 *
 * <p>A {@code meta.json} fájlba kerül, hogy minden eredményről utólag is kiderüljön, melyik
 * eszköz, milyen beállítással, milyen bemenetből, mennyi idő alatt készítette. Ez a
 * reprodukálhatósághoz (tématerv, április) és a futásidő-mérésekhez (K4) kell.</p>
 *
 * @param tool           a builder azonosítója, például {@code soot}
 * @param toolVersion    az eszköz verziója, például {@code 4.7.1}; {@code external}, ha nem állapítható meg
 * @param strategy       a használt gráfépítési stratégia
 * @param inputKind      a bemenet fajtája (bájtkód vagy forrás)
 * @param input          a bemenet abszolút, normalizált útvonala szövegként
 * @param scope          a gráf hatóköre (csak alkalmazás, vagy könyvtárral együtt)
 * @param signatureStyle a csúcsazonosítók stílusa
 * @param project        a projekt neve
 * @param projectVersion a projekt verziója
 * @param createdAt      a gráfépítés kezdetének időpontja (UTC)
 * @param buildMillis    a gráfépítés futásideje ezredmásodpercben (a kiírás nélkül)
 */
public record GraphMetadata(
        String tool,
        String toolVersion,
        Strategy strategy,
        InputKind inputKind,
        String input,
        Scope scope,
        SignatureStyle signatureStyle,
        String project,
        String projectVersion,
        Instant createdAt,
        long buildMillis) {

    /**
     * Másolat a megadott futásidővel; minden más mező változatlan.
     * A builder alaposztálya hívja a mérés végén.
     *
     * @param millis a mért futásidő ezredmásodpercben
     * @return új példány a beírt futásidővel
     */
    public GraphMetadata withBuildMillis(long millis) {
        return new GraphMetadata(tool, toolVersion, strategy, inputKind, input, scope, signatureStyle,
                project, projectVersion, createdAt, millis);
    }
}
