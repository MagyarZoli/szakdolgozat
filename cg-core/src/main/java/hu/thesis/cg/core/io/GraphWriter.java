package hu.thesis.cg.core.io;

import hu.thesis.cg.core.model.CallGraph;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Gráf kiírása egy kimeneti könyvtárba.
 *
 * <p>Új kimeneti formátumhoz (például GraphML, bináris) új implementáció kell; a builderek és a
 * modell nem változnak.</p>
 */
public interface GraphWriter {

    /**
     * A gráf kiírása.
     *
     * @param graph     a kiírandó gráf
     * @param outputDir a célkönyvtár; ha nem létezik, létrejön. A benne lévő azonos nevű fájlok felülíródnak
     * @throws IOException írási hiba esetén
     */
    void write(CallGraph graph, Path outputDir) throws IOException;
}
