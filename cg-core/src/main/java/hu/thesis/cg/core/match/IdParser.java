package hu.thesis.cg.core.match;

import hu.thesis.cg.core.signature.MethodSignature;
import hu.thesis.cg.core.signature.SignatureStyle;

import java.util.Optional;

/**
 * Tetszőleges alakú metódusazonosító engedékeny értelmezése MethodSignature -ré.
 */
public final class IdParser {

    /** Nem példányosítható segédosztály. */
    private IdParser() {
    }

    /**
     * Az azonosító értelmezése.
     */
    public static Optional<MethodSignature> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String s = stripGenerics(raw.trim());
        try {
            return Optional.of(SignatureStyle.JVM.parse(eraseTypeVariables(s)));
        } catch (IllegalArgumentException | IndexOutOfBoundsException jvmFailed) {
            try {
                return Optional.of(SignatureStyle.JAVA.parse(s));
            } catch (IllegalArgumentException | IndexOutOfBoundsException javaFailed) {
                return Optional.empty();
            }
        }
    }

    /**
     * A <...> részek (akár egymásba ágyazva) eltávolítása, a < init > és a < clinit > kivételével.
     */
    static String stripGenerics(String s) {
        StringBuilder out = new StringBuilder(s.length());
        int depth = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (depth == 0 && c == '<' && (s.startsWith("<init>", i) || s.startsWith("<clinit>", i))) {
                int end = s.indexOf('>', i);
                out.append(s, i, end + 1);
                i = end;
            } else if (c == '<') {
                depth++;
            } else if (c == '>' && depth > 0) {
                depth--;
            } else if (depth == 0) {
                out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * JVM-descriptorban a típusváltozók (T< név >;) cseréje Ljava/lang/Object;-re.
     * Csak a zárójeles résztől kezdve dolgozik, és a  L...; referenciatípusok belsejét
     * érintetlenül hagyja. Ha a szöveg nem JVM-alakú, változatlanul adja vissza (a JVM-értelmezés
     * úgyis elbukik rajta).
     */
    static String eraseTypeVariables(String s) {
        int open = s.indexOf('(');
        if (open < 0) {
            return s;
        }
        StringBuilder out = new StringBuilder(s.substring(0, open + 1));
        int i = open + 1;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == 'L' || c == 'T') {
                int semi = s.indexOf(';', i);
                if (semi < 0) {
                    out.append(s, i, s.length());
                    break;
                }
                out.append(c == 'T' ? "Ljava/lang/Object;" : s.substring(i, semi + 1));
                i = semi + 1;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
