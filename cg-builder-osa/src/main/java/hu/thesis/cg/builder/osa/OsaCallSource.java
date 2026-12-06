package hu.thesis.cg.builder.osa;

import hu.thesis.cg.core.api.ToolSettings;
import hu.thesis.cg.core.io.Csv;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Az OSA hívási éleinek forrása (cserélhető stratégia).
 *
 * <p>A metódusok listája az OSA {@code -Method.csv} fájljából jön, a hívási élek exportálásának
 * pontos módját és formátumát viszont még egy valódi OSA-kimeneten kell rögzíteni. Ezért ez külön
 * interfész: amint ismert a formátum, egy új implementáció kell, és a builder többi része
 * változatlan marad.</p>
 *
 * <p>A választás a {@code osa.calls.source} beállítással történik, lásd {@link #from(ToolSettings)}.</p>
 */
interface OsaCallSource {

    /**
     * Egy hívás az OSA {@code LongName} alakú azonosítóival, még a gráfcsúcsokhoz rendelés előtt.
     *
     * @param callerLongName a hívó metódus LongName-je
     * @param calleeLongName a hívott metódus LongName-je
     * @param line           a hívás sora, vagy {@code -1}, ha nem ismert
     */
    record RawCall(String callerLongName, String calleeLongName, int line) {
    }

    /**
     * Az élek beolvasása.
     *
     * @param osaResultsDir az OSA kimeneti (munka)könyvtára
     * @return a hívások; üres lista, ha a forrás nem ad éleket
     * @throws IOException ha a forrásfájl hiányzik vagy hibás
     */
    List<RawCall> read(Path osaResultsDir) throws IOException;

    /**
     * Emberi olvasásra szánt leírás a naplóhoz és a hibaüzenetekhez.
     *
     * @return például {@code CSV élforrás (*-Calls.csv)}
     */
    String describe();

    /**
     * A beállításoknak megfelelő élforrás.
     *
     * @param settings az eszközbeállítások; az {@code osa.calls.source} értéke {@code none}
     *                 (alapértelmezés) vagy {@code csv}, utóbbinál az {@code osa.calls.file} a glob-minta
     * @return az élforrás
     * @throws IllegalArgumentException ismeretlen {@code osa.calls.source} érték esetén
     */
    static OsaCallSource from(ToolSettings settings) {
        String kind = settings.get("osa.calls.source").orElse("none");
        return switch (kind) {
            case "csv" -> new CsvCallSource(settings.get("osa.calls.file").orElse("*-Calls.csv"));
            case "none" -> new NoCallSource();
            default -> throw new IllegalArgumentException("Ismeretlen osa.calls.source: " + kind + " (csv | none)");
        };
    }

    /**
     * Nincs élforrás beállítva: a gráf csak csúcsokat tartalmaz. A builder ilyenkor figyelmeztet,
     * hogy a hiány ne maradjon észrevétlen.
     */
    final class NoCallSource implements OsaCallSource {

        /** Állapot nélküli. */
        NoCallSource() {
        }

        /**
         * {@inheritDoc}
         *
         * @return mindig üres lista
         */
        @Override
        public List<RawCall> read(Path osaResultsDir) {
            return List.of();
        }

        @Override
        public String describe() {
            return "nincs élforrás beállítva (osa.calls.source=none), a gráf csak csúcsokat tartalmaz";
        }
    }

    /**
     * Élek egy CSV-fájlból. A fejlécben {@code caller} és {@code callee} oszlop kötelező,
     * {@code line} opcionális; az azonosítók LongName alakúak.
     *
     * <pre>
     * caller,callee,line
     * p.App.main([Ljava/lang/String;)V,p.App$Worker.run()V,7
     * </pre>
     *
     * <p>Átmeneti megoldás: így bármilyen külső exportáló (például egy szkript az OSA belső gráfjából)
     * kimenete bekapcsolható, amíg a natív formátum nincs rögzítve.</p>
     */
    final class CsvCallSource implements OsaCallSource {

        /** A fájlnév glob-mintája, például {@code *-Calls.csv}. */
        private final String glob;

        /**
         * Élforrás egy glob-mintával megadott fájlhoz.
         *
         * @param glob a fájlnév glob-mintája; az első egyező fájl lesz a forrás a könyvtárfában
         */
        CsvCallSource(String glob) {
            this.glob = glob;
        }

        /**
         * {@inheritDoc}
         *
         * @throws IOException ha nincs a mintának megfelelő fájl, vagy hiányzik a {@code caller} /
         *                     {@code callee} oszlop
         * @throws NumberFormatException ha a {@code line} oszlop nem üres és nem szám
         */
        @Override
        public List<RawCall> read(Path osaResultsDir) throws IOException {
            var matcher = osaResultsDir.getFileSystem().getPathMatcher("glob:" + glob);
            Path file;
            try (var s = Files.walk(osaResultsDir)) {
                file = s.filter(p -> matcher.matches(p.getFileName())).findFirst()
                        .orElseThrow(() -> new IOException("Nincs '" + glob + "' fájl itt: " + osaResultsDir));
            }
            List<RawCall> calls = new ArrayList<>();
            try (BufferedReader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                List<String> cols = Csv.parse(r.readLine());
                int caller = cols.indexOf("caller");
                int callee = cols.indexOf("callee");
                int line = cols.indexOf("line");
                if (caller < 0 || callee < 0) {
                    throw new IOException(file + ": 'caller' és 'callee' oszlop kell. Fejléc: " + cols);
                }
                String row;
                while ((row = r.readLine()) != null) {
                    if (!row.isBlank()) {
                        List<String> f = Csv.parse(row);
                        int ln = line >= 0 && line < f.size() && !f.get(line).isBlank()
                                ? Integer.parseInt(f.get(line).trim()) : -1;
                        calls.add(new RawCall(f.get(caller), f.get(callee), ln));
                    }
                }
            }
            return calls;
        }

        @Override
        public String describe() {
            return "CSV élforrás (" + glob + ")";
        }
    }
}
