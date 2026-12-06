package hu.thesis.cg.core.model;

/**
 * A hívás fajtája, a bájtkód hívóutasításaihoz igazítva.
 *
 * <p>A K1 kutatási kérdésnél hasznos: a stratégiák közti különbség szinte teljesen a
 * {@link #VIRTUAL} és {@link #INTERFACE} hívásokból ered, mert csak ezeknek lehet több célpontja.</p>
 */
public enum CallKind {
    /** {@code invokestatic}: statikus metódus, a cél egyértelmű. */
    STATIC,
    /** {@code invokevirtual}: példánymetódus osztálytípuson, polimorf lehet. */
    VIRTUAL,
    /** {@code invokeinterface}: példánymetódus interfésztípuson, polimorf lehet. */
    INTERFACE,
    /** {@code invokespecial}: konstruktor, privát metódus vagy {@code super.m()}; a cél egyértelmű. */
    SPECIAL,
    /** {@code invokedynamic}: lambda, metódusreferencia, string-összefűzés (Java 9+). */
    DYNAMIC,
    /** Implicit statikus inicializáló hívás (az osztály első használatakor). */
    STATIC_INIT,
    /** Egyéb, az eszköz által modellezett implicit hívás (szál indítása, finalize, reflexió stb.). */
    OTHER,
    /** Az eszköz nem adja meg a hívás fajtáját (például az OSA élei). */
    UNKNOWN
}
