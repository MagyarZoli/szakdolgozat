package hu.thesis.cg.core.api;

import hu.thesis.cg.core.model.CallGraph;

import java.util.Set;

/**
 * Egy hívásigráf-előállító eszköz egységes interfésze.
 *
 * <p>A CLI és a többi modul csak ezt az interfészt ismeri, egyik konkrét eszközt sem.
 * Megvalósításhoz nem közvetlenül ezt, hanem az {@link AbstractCallGraphBuilder}-t érdemes
 * kiterjeszteni, mert az elvégzi a közös lépéseket.</p>
 *
 * <h2>Új eszköz bevezetése</h2>
 * <ol>
 *   <li>Új Maven-modul ({@code cg-builder-<név>}), benne egy {@link AbstractCallGraphBuilder} leszármazott.</li>
 *   <li>A {@code META-INF/services/hu.thesis.cg.core.api.CallGraphBuilder} fájlba az osztály teljes neve.</li>
 *   <li>A modul felvétele a {@code cg-cli} függőségei közé ({@code runtime} scope).</li>
 * </ol>
 * <p>A {@link BuilderRegistry} ezután magától megtalálja, a CLI kódját nem kell módosítani.</p>
 *
 * <p>A megvalósításnak paraméter nélküli publikus konstruktorral kell rendelkeznie
 * (a {@link java.util.ServiceLoader} így példányosít).</p>
 */
public interface CallGraphBuilder {

    /**
     * Rövid, egyedi azonosító; a CLI {@code --tool} kapcsolója ezzel választ.
     *
     * @return például {@code soot}, {@code osa}; kisbetűs, szóköz nélkül
     */
    String id();

    /**
     * Egysoros leírás a {@code cg tools} listához.
     *
     * @return a leírás
     */
    String description();

    /**
     * A használt eszköz verziója; a metaadatokba kerül.
     *
     * @return például {@code 4.7.1}, vagy {@code unknown} / {@code external}, ha nem állapítható meg
     */
    String toolVersion();

    /**
     * A támogatott gráfépítési stratégiák.
     *
     * @return nem üres halmaz
     */
    Set<Strategy> supportedStrategies();

    /**
     * A támogatott bemenetfajták.
     *
     * @return nem üres halmaz
     */
    Set<InputKind> supportedInputs();

    /**
     * A hívási gráf előállítása.
     *
     * @param request a futás paraméterei
     * @return a felépített gráf, kitöltött metaadatokkal (futásidővel együtt)
     * @throws BuildException ha a kérés nem támogatott, a bemenet hibás, vagy az eszköz hibát jelez
     */
    CallGraph build(BuildRequest request) throws BuildException;
}
