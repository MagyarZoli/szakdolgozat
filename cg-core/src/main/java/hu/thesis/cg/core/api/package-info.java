/**
 * A gráfépítők (builderek) szerződése és a futtatásukhoz szükséges típusok.
 *
 * <h2>Szereplők</h2>
 * <ul>
 *   <li>{@link hu.thesis.cg.core.api.CallGraphBuilder}: az interfész, amelyet minden eszköz megvalósít;</li>
 *   <li>{@link hu.thesis.cg.core.api.AbstractCallGraphBuilder}: közös alaposztály (sablonmetódus):
 *       ellenőrzés, metaadatok, időmérés;</li>
 *   <li>{@link hu.thesis.cg.core.api.BuildRequest}: egy futás összes paramétere;</li>
 *   <li>{@link hu.thesis.cg.core.api.BuilderRegistry}: a classpath-on lévő builderek felderítése
 *       ({@code ServiceLoader});</li>
 *   <li>{@link hu.thesis.cg.core.api.ToolSettings}: gépenkénti beállítások (például OSA útvonala);</li>
 *   <li>{@link hu.thesis.cg.core.api.Strategy}, {@link hu.thesis.cg.core.api.InputKind},
 *       {@link hu.thesis.cg.core.api.Scope}: a futás választható dimenziói.</li>
 * </ul>
 *
 * <h2>Egy futás menete</h2>
 * <pre>
 *  CLI ──BuildRequest──▶ BuilderRegistry.require("soot")
 *                              │
 *                              ▼
 *        AbstractCallGraphBuilder.build(request)
 *          1. validate(request)        stratégia, bemenetfajta, létezik-e a bemenet
 *          2. new CallGraph(metadata)
 *          3. populate(request, graph) ← eszközspecifikus rész
 *          4. futásidő beírása
 *                              │
 *                              ▼
 *                         CallGraph ──▶ CsvGraphFormat.write(...)
 * </pre>
 */
package hu.thesis.cg.core.api;
