package hu.thesis.cg.core.match;

import hu.thesis.cg.core.signature.MethodSignature;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A párosítás szintjei, a legszigorúbbtól a legengedékenyebbig.
 */
public enum MatchLevel {

    /** Az eredeti azonosítók szövegesen azonosak. */
    EXACT {
        @Override
        String key(MethodSignature s) {
            throw new UnsupportedOperationException("EXACT a nyers azonosítót használja");
        }

        @Override
        String queryKey(MethodRef ref) {
            return ref.id();
        }
    },

    /** Normalizált teljes leírás (osztály, név, paraméterek, visszatérési típus). */
    NORMALIZED {
        @Override
        String key(MethodSignature s) {
            return base(s) + params(s.parameterTypes()) + normType(s.returnType());
        }
    },

    /** Normalizált leírás visszatérési típus nélkül. */
    NO_RETURN_TYPE {
        @Override
        String key(MethodSignature s) {
            return base(s) + params(s.parameterTypes());
        }
    },

    /**
     * Konstruktorok a fordító által betett vezető paraméterek nélkül.
     */
    IMPLICIT_PARAMS {
        @Override
        String key(MethodSignature s) {
            return NO_RETURN_TYPE.key(s);
        }

        @Override
        Set<String> targetKeys(MethodRef ref) {
            MethodSignature s = ref.signature();
            if (s == null || !s.isConstructor() || s.parameterTypes().isEmpty()) {
                return Set.of();
            }
            Set<String> keys = new LinkedHashSet<>();
            List<String> p = s.parameterTypes();
            int dollar = s.className().lastIndexOf('$');
            if (dollar > 0 && normType(p.get(0)).equals(normClass(s.className().substring(0, dollar)))) {
                keys.add(base(s) + params(p.subList(1, p.size())));
            }
            if (p.size() >= 2 && p.get(0).equals("java.lang.String") && p.get(1).equals("int")) {
                keys.add(base(s) + params(p.subList(2, p.size())));
            }
            return keys;
        }
    },

    /** Paramétertípusok csomag nélkül (csak az egyszerű név és a tömbdimenzió). */
    SIMPLE_TYPES {
        @Override
        String key(MethodSignature s) {
            return base(s) + "(" + s.parameterTypes().stream().map(MatchLevel::simpleType)
                    .collect(Collectors.joining(",")) + ")";
        }
    },

    /** Csak osztály, név és a paraméterek száma. */
    ARITY {
        @Override
        String key(MethodSignature s) {
            return base(s) + "/" + s.parameterTypes().size();
        }
    };

    /** A szint kulcsa egy értelmezett leírásból. */
    abstract String key(MethodSignature s);

    /** A lekérdező (például adathalmaz-) oldal kulcsa. */
    String queryKey(MethodRef ref) {
        return ref.signature() == null ? null : key(ref.signature());
    }

    /**
     * A cél (gráfcsúcs) oldal kulcsai, amelyekkel az indexbe kerül. Alapesetben azonos a
     * queryKey-jel; az IMPLICIT_PARAMS több változatot is adhat.
     */
    Set<String> targetKeys(MethodRef ref) {
        String k = queryKey(ref);
        return k == null ? Set.of() : Set.of(k);
    }

    // ---- Normalizáló segédfüggvények (mindkét oldalra ugyanaz fut) ----

    /**
     * Osztálynév normalizálása: a belső osztály elválasztója (.) lesz.
     */
    static String normClass(String className) {
        return className.replace('$', '.');
    }

    /**
     * Metódusnév normalizálása: ha a név az osztály egyszerű nevével azonos (forrás alapú eszközök
     * így nevezik a konstruktort), < init > lesz.
     */
    static String normName(MethodSignature s) {
        String cls = s.className();
        String simple = cls.substring(Math.max(cls.lastIndexOf('.'), cls.lastIndexOf('$')) + 1);
        return s.methodName().equals(simple) ? MethodSignature.CONSTRUCTOR_NAME : s.methodName();
    }

    /**
     * Típusnév normalizálása: generikusok nélkül, varargs helyett tömb, ($) helyett (.).
     *
     */
    static String normType(String type) {
        String t = IdParser.stripGenerics(type).trim();
        if (t.endsWith("...")) {
            t = t.substring(0, t.length() - 3) + "[]";
        }
        return t.replace('$', '.');
    }

    /**
     * Típus egyszerű neve: a normalizált típus utolsó pont utáni része, a tömbdimenzióval együtt.
     */
    static String simpleType(String type) {
        String t = normType(type);
        int bracket = t.indexOf('[');
        String base = bracket < 0 ? t : t.substring(0, bracket);
        String dims = bracket < 0 ? "" : t.substring(bracket);
        return base.substring(base.lastIndexOf('.') + 1) + dims;
    }

    /**
     * A kulcsok közös eleje: normalizált osztály és név.
     */
    static String base(MethodSignature s) {
        return normClass(s.className()) + "#" + normName(s);
    }

    /** Normalizált paraméterlista zárójelben. */
    static String params(List<String> params) {
        return "(" + params.stream()
                .map(MatchLevel::normType)
                .collect(Collectors.joining(",")) + ")";
    }
}
