/**
 * Soot alapú gráfépítő: bájtkódból (jar vagy class-könyvtár), CHA stratégiával.
 *
 * <h2>Osztályok</h2>
 * <ul>
 *   <li>{@link hu.thesis.cg.builder.soot.SootCallGraphBuilder}: a builder; a Soot beállítása és
 *       futtatása;</li>
 *   <li>{@code SootGraphConverter}: a Soot saját hívásigráf-modelljének átalakítása az egységes
 *       {@link hu.thesis.cg.core.model.CallGraph}-ba.</li>
 * </ul>
 *
 * <h2>Hogyan működik a Soot</h2>
 * <ol>
 *   <li>A {@code Scene} betölti az összes osztályt a bemenetből ({@code process_dir}) és a
 *       classpath-ról; a bemenet osztályai lesznek az <i>alkalmazásosztályok</i>, a többi könyvtári.</li>
 *   <li>A {@code cg} fázis felépíti a hívási gráfot a beállított algoritmussal ({@code cg.cha}).</li>
 *   <li>Az eredmény a {@code Scene.v().getCallGraph()}: {@code Edge} objektumok
 *       (hívó metódus, hívott metódus, hívás helye, fajtája).</li>
 * </ol>
 *
 * <p>A Soot globális állapotot használ ({@code G}, {@code Scene}, {@code Options} singletonok),
 * ezért egy JVM-en belül egyszerre csak egy elemzés futhat, és minden futás előtt
 * {@code G.reset()} kell.</p>
 *
 * <p>Regisztráció: {@code META-INF/services/hu.thesis.cg.core.api.CallGraphBuilder}.</p>
 */
package hu.thesis.cg.builder.soot;
