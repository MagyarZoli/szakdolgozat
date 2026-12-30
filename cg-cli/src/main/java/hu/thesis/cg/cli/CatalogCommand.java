package hu.thesis.cg.cli;

import hu.thesis.cg.graphlet.GraphletCatalog;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * {@code cg catalog}: a 2–4 csúcsú irányított graflet- és orbitkatalógus kiírása CSV-be.
 *
 * <p>A katalógus nem függ a vizsgált programtól; a dolgozathoz (a graflet-típusok és orbitok
 * táblázata) és a Python-elemzéshez (a kódok feloldása) kell. Kimenet:
 * {@code graphlets.csv} és {@code orbits.csv}, lásd {@link GraphletCatalog#writeCsv}.</p>
 */
@Command(name = "catalog",
        mixinStandardHelpOptions = true,
        description = "A 2–4 csúcsú irányított graflet- és orbitkatalógus kiírása (graphlets.csv, orbits.csv).")
final class CatalogCommand implements Callable<Integer> {

    /** A kimeneti könyvtár. */
    @Option(names = {"-o", "--out"}, defaultValue = "results/graphlet-catalog", paramLabel = "KÖNYVTÁR",
            description = "Kimeneti könyvtár (alapértelmezés: ${DEFAULT-VALUE}).")
    Path out;

    /** A picocli példányosítja. */
    CatalogCommand() {
    }

    /**
     * A katalógus kiírása és méretenkénti összesítése.
     *
     * @return mindig 0
     * @throws Exception írási hiba esetén; a picocli kiírja, kód: 1
     */
    @Override
    public Integer call() throws Exception {
        GraphletCatalog cat = GraphletCatalog.standard();
        cat.writeCsv(out);
        System.out.printf("%-8s%10s%10s%n", "MÉRET", "GRAFLET", "ORBIT");
        for (int k = GraphletCatalog.MIN_SIZE; k <= GraphletCatalog.MAX_SIZE; k++) {
            System.out.printf("%-8d%10d%10d%n", k, cat.graphlets(k).size(), cat.orbits(k).size());
        }
        System.out.println("Kimenet: " + out.toAbsolutePath().normalize());
        return 0;
    }
}
