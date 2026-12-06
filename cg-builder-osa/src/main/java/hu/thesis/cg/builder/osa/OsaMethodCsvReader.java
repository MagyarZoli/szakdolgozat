package hu.thesis.cg.builder.osa;

import hu.thesis.cg.core.io.Csv;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Az OSA {@code <projekt>-Method.csv} kimenetének olvasása.
 *
 * <p>Az oszlopokat a fejlécbeli <b>nevük</b> alapján keressük ({@code LongName} kötelező,
 * {@code Path} és {@code Line} opcionális), nem a pozíciójuk szerint, így az OSA-verziók közötti
 * oszlopsorrend-eltérés nem okoz gondot. Az esetleges UTF-8 BOM-ot a fejléc elejéről levágja.</p>
 */
final class OsaMethodCsvReader {

    /** Az OSA metódus szintű CSV-jének névvége. */
    static final String METHOD_CSV_SUFFIX = "-Method.csv";

    /** Állapot nélküli olvasó. */
    OsaMethodCsvReader() {
    }

    /**
     * A legfrissebb {@code *-Method.csv} megkeresése a könyvtárfában.
     *
     * <p>Az OSA a kimenetet {@code <resultsDir>/<projekt>/java/<dátum>/} alá írja, ezért
     * rekurzívan keresünk; több találat esetén (több futás) a legutóbb módosított nyer.</p>
     *
     * @param root a keresés gyökere (általában a munkakönyvtár)
     * @return a fájl útvonala, vagy üres, ha a gyökér nem létezik vagy nincs találat
     * @throws IOException ha a könyvtárfa bejárása nem sikerül
     */
    static Optional<Path> findMethodCsv(Path root) throws IOException {
        if (!Files.isDirectory(root)) {
            return Optional.empty();
        }
        try (Stream<Path> s = Files.walk(root)) {
            return s.filter(p -> p.getFileName().toString().endsWith(METHOD_CSV_SUFFIX))
                    .max(Comparator.comparingLong(OsaMethodCsvReader::lastModified));
        }
    }

    /**
     * Utolsó módosítás ideje, hiba esetén 0 (így az olvashatatlan fájl sosem lesz a „legfrissebb”).
     *
     * @param p a fájl
     * @return ezredmásodperc az epoch óta
     */
    private static long lastModified(Path p) {
        try {
            return Files.getLastModifiedTime(p).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }

    /**
     * A fájl beolvasása.
     *
     * @param csv a {@code -Method.csv} útvonala
     * @return a metódusok a fájlbeli sorrendben; üres lista, ha a fájl üres. Az üres sorokat átugorja
     * @throws IOException ha a fájl nem olvasható, vagy nincs {@code LongName} oszlop
     */
    List<OsaMethod> read(Path csv) throws IOException {
        List<OsaMethod> out = new ArrayList<>();
        try (BufferedReader r = Files.newBufferedReader(csv, StandardCharsets.UTF_8)) {
            String header = r.readLine();
            if (header == null) {
                return out;
            }
            List<String> cols = Csv.parse(stripBom(header));
            int longName = indexOf(cols, "LongName", csv);
            int path = cols.indexOf("Path");
            int line = cols.indexOf("Line");

            String row;
            while ((row = r.readLine()) != null) {
                if (row.isBlank()) {
                    continue;
                }
                List<String> f = Csv.parse(row);
                out.add(new OsaMethod(f.get(longName),
                        path >= 0 && path < f.size() && !f.get(path).isBlank() ? f.get(path) : null,
                        line >= 0 && line < f.size() ? parseIntOr(f.get(line), -1) : -1));
            }
        }
        return out;
    }

    /**
     * Kötelező oszlop indexe.
     *
     * @param cols a fejléc mezői
     * @param name az oszlop neve
     * @param csv  a fájl (a hibaüzenethez)
     * @return az oszlop indexe
     * @throws IOException ha nincs ilyen oszlop; az üzenet tartalmazza a teljes fejlécet
     */
    private static int indexOf(List<String> cols, String name, Path csv) throws IOException {
        int i = cols.indexOf(name);
        if (i < 0) {
            throw new IOException(csv + ": nincs '" + name + "' oszlop. Fejléc: " + cols);
        }
        return i;
    }

    /**
     * A UTF-8 bájtsorrendjel (BOM) levágása; egyes Windows-eszközök a fájl elejére írják.
     *
     * @param s a fejléc
     * @return a BOM nélküli fejléc
     */
    private static String stripBom(String s) {
        return s.startsWith("﻿") ? s.substring(1) : s;
    }

    /**
     * Egész szám értelmezése hibatűrően.
     *
     * @param s        a szöveg
     * @param fallback az érték, ha a szöveg nem szám
     * @return a szám vagy a {@code fallback}
     */
    private static int parseIntOr(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
