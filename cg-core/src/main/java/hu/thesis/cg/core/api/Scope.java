package hu.thesis.cg.core.api;

/**
 * A gráf hatóköre: milyen metódusok kerüljenek csúcsként a gráfba.
 *
 * <p>Mindkét esetben csak az alkalmazásból <i>induló</i> élek kerülnek be; a könyvtárak belső
 * hívásait (például JDK → JDK) sosem követjük, mert a gráf mérete nagyságrendekkel nőne.</p>
 */
public enum Scope {
    /** Csak az elemzett alkalmazás metódusai; a könyvtárba mutató élek kimaradnak. */
    APPLICATION_ONLY,
    /**
     * Az alkalmazásból közvetlenül hívott könyvtári metódusok is csúcsok lesznek
     * {@link hu.thesis.cg.core.model.MethodFlag#LIBRARY} jelzővel (alapértelmezés).
     * Utólag szűrhető, ezért ez a biztonságosabb választás.
     */
    WITH_LIBRARY
}
