/**
 * Az eszközfüggetlen hívásigráf-modell.
 *
 * <p>Minden builder ide konvertál, és minden további lépés (kiírás, statisztika, párosítás,
 * graflet-számlálás) csak ezt a modellt ismeri. Szerkezete:</p>
 * <ul>
 *   <li>{@link hu.thesis.cg.core.model.CallGraph}: a gráf (csúcsok + élek + metaadatok);</li>
 *   <li>{@link hu.thesis.cg.core.model.MethodNode}: csúcs = metódus, nyelvi jelzőkkel
 *       ({@link hu.thesis.cg.core.model.MethodFlag});</li>
 *   <li>{@link hu.thesis.cg.core.model.CallEdge}: irányított él = hívás, a hívás fajtájával
 *       ({@link hu.thesis.cg.core.model.CallKind});</li>
 *   <li>{@link hu.thesis.cg.core.model.GraphMetadata}: hogyan készült a gráf (reprodukálhatóság);</li>
 *   <li>{@link hu.thesis.cg.core.model.NodeFactory}: a csúcsok egységes létrehozása.</li>
 * </ul>
 *
 * <p>A csúcsok és élek immutable {@code record}-ok, így szálbiztosan megoszthatók a későbbi
 * párhuzamos graflet-számlálásnál.</p>
 */
package hu.thesis.cg.core.model;
