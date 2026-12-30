/**
 * Graflet-számlálás: a hívási gráf kis, összefüggő, irányított részgráfjainak felsorolása, és
 * belőlük metódus szintű jellemzők előállítása (tématerv, december).
 *
 * <h2>Fogalmak</h2>
 * <ul>
 *   <li><b>graflet</b>: egy 2–4 csúcsú, gyengén összefüggő, irányított gráf izomorfia-osztálya
 *       ({@link hu.thesis.cg.graphlet.Graphlet}). A hívási gráf egy csúcshalmaza akkor számít egy graflet
 *       előfordulásának, ha a halmaz <i>indukált</i> részgráfja (a halmazon belüli összes él) összefüggő;</li>
 *   <li><b>orbit</b>: a grafleten belül az azonos szerepű csúcspozíciók osztálya
 *       ({@link hu.thesis.cg.graphlet.Orbit});</li>
 *   <li><b>orbitjellemző</b>: egy metódusnál orbitonként azoknak az előfordulásoknak a száma, amelyekben
 *       a metódus az adott pozícióban áll.</li>
 * </ul>
 *
 * <h2>Egyszerűsítések (a klasszikus definíció szerint)</h2>
 * <ul>
 *   <li>a hurokéleket (közvetlen rekurzió) figyelmen kívül hagyjuk; a rekurziót kezelő kiterjesztés
 *       januári feladat (K2);</li>
 *   <li>a többszörös éleket (ugyanaz a hívás több sorban) egy élnek vesszük;</li>
 *   <li>az oda-vissza élpár (kölcsönös hívás) megmarad, ez különbözteti meg az irányított grafleteket.</li>
 * </ul>
 *
 * <h2>Szereplők</h2>
 * <ul>
 *   <li>{@link hu.thesis.cg.graphlet.GraphletCatalog}: a 2, 13 és 199 graflet, illetve a 3, 30 és 697
 *       orbit katalógusa, kanonikus alakkal és keresőtáblákkal.</li>
 * </ul>
 *
 * <p>A döntések indoklása: {@code docs/decisions/0005-grafletek.md}.</p>
 */
package hu.thesis.cg.graphlet;
