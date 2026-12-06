package hu.thesis.cg.core.io;

import hu.thesis.cg.core.model.CallGraph;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Korábban kiírt gráf visszaolvasása, például a {@code cg stats} és a későbbi graflet-számlálás
 * számára (így a drága gráfépítést nem kell megismételni).
 */
public interface GraphReader {

    /**
     * A gráf beolvasása.
     *
     * @param graphDir a {@link GraphWriter} által írt könyvtár
     * @return a beolvasott gráf, metaadatokkal együtt
     * @throws IOException ha valamelyik fájl hiányzik, nem olvasható, vagy formátuma hibás
     */
    CallGraph read(Path graphDir) throws IOException;
}
