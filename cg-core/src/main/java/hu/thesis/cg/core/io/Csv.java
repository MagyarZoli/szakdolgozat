package hu.thesis.cg.core.io;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimális CSV-kezelés az RFC 4180 szerint: vessző az elválasztó, a vesszőt, idézőjelet vagy
 * sortörést tartalmazó mezők idézőjelek közé kerülnek, a mezőn belüli idézőjel megduplázódik.
 *
 * <p>Szándékosan nincs külső függőség, a formátum egyszerű. Korlát: a {@link #parse} egy sort
 * dolgoz fel, így sortörést tartalmazó mezőket nem tud visszaolvasni (a mi adatainkban ilyen nincs).</p>
 */
public final class Csv {

    /** Nem példányosítható segédosztály. */
    private Csv() {
    }

    /**
     * Egy sor összeállítása.
     *
     * @param fields a mezők; a {@code null} üres mezőként, minden más a {@code toString()}-jével kerül ki
     * @return a CSV-sor sortörés nélkül
     */
    public static String row(Object... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(fields[i] == null ? "" : fields[i].toString()));
        }
        return sb.toString();
    }

    /**
     * Egy mező szükség szerinti idézése.
     *
     * @param s a mező szövege
     * @return változatlanul, ha nincs benne különleges karakter; különben idézőjelek között,
     *         a belső idézőjeleket megduplázva
     */
    static String escape(String s) {
        if (s.indexOf(',') < 0 && s.indexOf('"') < 0 && s.indexOf('\n') < 0 && s.indexOf('\r') < 0) {
            return s;
        }
        return '"' + s.replace("\"", "\"\"") + '"';
    }

    /**
     * Egy sor mezőkre bontása (a {@link #row} fordítottja).
     *
     * @param line a CSV-sor sortörés nélkül
     * @return a mezők idézőjelek nélkül; üres sor esetén egyetlen üres mező
     */
    public static List<String> parse(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString());
        return out;
    }
}
