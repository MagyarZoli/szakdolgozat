package hu.thesis.cg.core.io;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lapos (egymásba nem ágyazott) JSON-objektum írása és olvasása a {@code meta.json} számára.
 *
 * <p>Csak szöveg, szám, logikai és {@code null} értéket kezel, tömböt és beágyazott objektumot
 * nem; ennél többre itt nincs szükség, és így nem kell külső JSON-könyvtár. Ha a metaadatok
 * később bonyolultabbak lesznek, érdemes Jacksonra cserélni.</p>
 */
public final class FlatJson {

    /** Nem példányosítható segédosztály. */
    private FlatJson() {
    }

    /**
     * Objektum kiírása, kulcsonként külön sorba, kétszóközös behúzással.
     *
     * @param values a kulcs–érték párok a kiírás sorrendjében; az érték {@link Number} vagy
     *               {@link Boolean} esetén idézőjel nélkül, {@code null} esetén {@code null}-ként,
     *               minden más esetben {@code toString()} után szövegként kerül ki
     * @return a JSON-szöveg záró sortöréssel
     */
    public static String write(Map<String, Object> values) {
        StringBuilder sb = new StringBuilder("{\n");
        int i = 0;
        for (Map.Entry<String, Object> e : values.entrySet()) {
            sb.append("  ").append(quote(e.getKey())).append(": ");
            Object v = e.getValue();
            if (v == null) {
                sb.append("null");
            } else if (v instanceof Number || v instanceof Boolean) {
                sb.append(v);
            } else {
                sb.append(quote(v.toString()));
            }
            sb.append(++i < values.size() ? ",\n" : "\n");
        }
        return sb.append("}\n").toString();
    }

    /**
     * Lapos objektum beolvasása.
     *
     * @param json a JSON-szöveg
     * @return a kulcs–érték párok a fájlbeli sorrendben; minden érték szövegként
     *         (számok is), a {@code null} érték Java {@code null}-ként
     * @throws IllegalArgumentException ha a szöveg nem lapos JSON-objektum
     */
    public static Map<String, String> read(String json) {
        Map<String, String> out = new LinkedHashMap<>();
        int i = json.indexOf('{') + 1;
        while (true) {
            i = skipWs(json, i);
            if (i >= json.length() || json.charAt(i) == '}') {
                return out;
            }
            if (json.charAt(i) == ',') {
                i++;
                continue;
            }
            StringBuilder key = new StringBuilder();
            i = readString(json, i, key);
            i = skipWs(json, i);
            if (json.charAt(i) != ':') {
                throw new IllegalArgumentException("Hiányzó ':' a JSON-ban, pozíció: " + i);
            }
            i = skipWs(json, i + 1);
            if (json.charAt(i) == '"') {
                StringBuilder val = new StringBuilder();
                i = readString(json, i, val);
                out.put(key.toString(), val.toString());
            } else {
                int end = i;
                while (end < json.length() && ",}\n\r ".indexOf(json.charAt(end)) < 0) {
                    end++;
                }
                String raw = json.substring(i, end);
                out.put(key.toString(), "null".equals(raw) ? null : raw);
                i = end;
            }
        }
    }

    /**
     * Szóközök átugrása.
     *
     * @param s a szöveg
     * @param i a kezdőpozíció
     * @return az első nem szóköz karakter pozíciója (vagy a szöveg hossza)
     */
    private static int skipWs(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
        return i;
    }

    /**
     * Idézőjeles JSON-szöveg beolvasása a feloldójelek ({@code \n}, {@code \"}, Unicode-escape stb.)
     * kezelésével.
     *
     * @param s   a teljes JSON-szöveg
     * @param i   a nyitó idézőjel pozíciója
     * @param out ide kerül a beolvasott szöveg
     * @return a záró idézőjel utáni pozíció
     * @throws IllegalArgumentException ha a pozíción nem idézőjel áll
     */
    private static int readString(String s, int i, StringBuilder out) {
        if (s.charAt(i) != '"') {
            throw new IllegalArgumentException("Szöveget vártam, pozíció: " + i);
        }
        i++;
        while (s.charAt(i) != '"') {
            char c = s.charAt(i);
            if (c == '\\') {
                char n = s.charAt(++i);
                switch (n) {
                    case 'n' -> out.append('\n');
                    case 't' -> out.append('\t');
                    case 'r' -> out.append('\r');
                    case 'u' -> {
                        out.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                        i += 4;
                    }
                    default -> out.append(n);
                }
            } else {
                out.append(c);
            }
            i++;
        }
        return i + 1;
    }

    /**
     * Szöveg JSON-szövegliterállá alakítása.
     *
     * @param s a szöveg
     * @return idézőjelek között, a különleges karakterek feloldójellel
     */
    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
