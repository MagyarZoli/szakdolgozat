package hu.thesis.cg.core.api;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.TreeMap;

/**
 * Gépenként eltérő eszközbeállítások (például az OSA telepítési útvonala), kulcs–érték párokként.
 *
 * <p>Betöltési sorrend, a későbbi felülírja a korábbit:</p>
 * <ol>
 *   <li>{@code config/tools.properties}: közös alapértékek, a repóban;</li>
 *   <li>{@code config/tools.local.properties}: a saját gép beállításai, gitignore-olt;</li>
 *   <li>{@code CG_<KULCS>} környezeti változók: pont helyett aláhúzás, nagybetűvel
 *       (például {@code osa.home} → {@code CG_OSA_HOME}).</li>
 * </ol>
 *
 * <p>Környezeti változó csak olyan kulcsot írhat felül, amely valamelyik fájlban szerepel
 * (akár üres értékkel); így a fájl egyben a beállítható kulcsok listája is.</p>
 *
 * <p>Immutable: a konstruktor másolatot készít.</p>
 */
public final class ToolSettings {

    /** A beállítások kulcs szerint rendezve (a determinisztikus kiírás miatt). */
    private final Map<String, String> values;

    /**
     * Beállítások közvetlenül egy táblából (tesztekhez; élesben a {@link #load(Path)} használandó).
     *
     * @param values a beállítások; a konstruktor másolatot készít
     */
    public ToolSettings(Map<String, String> values) {
        this.values = new TreeMap<>(values);
    }

    /**
     * Üres beállításkészlet (tesztekhez, illetve ha nincs konfigurációs könyvtár).
     *
     * @return beállítások nélküli példány
     */
    public static ToolSettings empty() {
        return new ToolSettings(Map.of());
    }

    /**
     * Beállítások betöltése a megadott konfigurációs könyvtárból, a fenti sorrendben.
     *
     * @param configDir a konfigurációs könyvtár (általában {@code config}); ha nem létezik,
     *                  az eredmény üres
     * @return a betöltött beállítások; az értékekről a szélső szóközök levágva
     * @throws IOException ha valamelyik fájl létezik, de nem olvasható
     */
    public static ToolSettings load(Path configDir) throws IOException {
        Map<String, String> map = new TreeMap<>();
        for (String name : new String[]{"tools.properties", "tools.local.properties"}) {
            Path file = configDir.resolve(name);
            if (Files.isRegularFile(file)) {
                Properties p = new Properties();
                try (Reader r = Files.newBufferedReader(file)) {
                    p.load(r);
                }
                p.stringPropertyNames().forEach(k -> map.put(k, p.getProperty(k).trim()));
            }
        }
        // Környezeti változók felülírják a fájlt
        for (String key : Map.copyOf(map).keySet()) {
            String env = System.getenv("CG_" + key.toUpperCase().replace('.', '_'));
            if (env != null && !env.isBlank()) {
                map.put(key, env.trim());
            }
        }
        return new ToolSettings(map);
    }

    /**
     * Egy beállítás értéke.
     *
     * @param key a kulcs, például {@code osa.home}
     * @return az érték, vagy üres {@link Optional}, ha nincs megadva vagy üres szöveg
     */
    public Optional<String> get(String key) {
        String v = values.get(key);
        return v == null || v.isBlank() ? Optional.empty() : Optional.of(v);
    }

    /**
     * Kötelező beállítás értéke.
     *
     * @param key a kulcs
     * @return a nem üres érték
     * @throws BuildException ha a beállítás hiányzik vagy üres; az üzenet megmondja, hol kell megadni
     */
    public String require(String key) throws BuildException {
        return get(key).orElseThrow(() -> new BuildException(
                "Hiányzó beállítás: '" + key + "' (config/tools.local.properties vagy CG_"
                        + key.toUpperCase().replace('.', '_') + " környezeti változó)"));
    }

    /**
     * Az összes beállítás.
     *
     * @return módosíthatatlan másolat
     */
    public Map<String, String> asMap() {
        return Map.copyOf(values);
    }
}
