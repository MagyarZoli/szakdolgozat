/**
 * Metódusazonosítás: a különböző eszközök jelöléseinek közös alakra hozása.
 *
 * <p>A tématerv szerint „ahány eszköz, annyiféleképp azonosítják a metódusokat”, ezért a gráfok
 * összevetéséhez és az adathalmazhoz párosításhoz egy közös azonosító kell. Ez a csomag adja:</p>
 * <ul>
 *   <li>{@link hu.thesis.cg.core.signature.MethodSignature}: a metódus szerkezetes, eszközfüggetlen
 *       leírása (osztály, név, paramétertípusok, visszatérési típus);</li>
 *   <li>{@link hu.thesis.cg.core.signature.SignatureStyle}: hogyan lesz ebből szöveges azonosító
 *       (és vissza), például az OSA {@code LongName} alakja;</li>
 *   <li>{@link hu.thesis.cg.core.signature.TypeNames}: átalakítás a Java-forrás és a JVM-descriptor
 *       típusjelölés között.</li>
 * </ul>
 *
 * <p>Az adatfolyam: minden builder a saját eszközének jelöléséből {@code MethodSignature}-t épít,
 * majd a kért {@code SignatureStyle} szerint ebből készül a csúcs azonosítója. Így a kanonikus
 * alak egyetlen helyen dől el.</p>
 *
 * <p>A döntés indoklása: {@code docs/decisions/0002-metodusazonosito.md}.</p>
 */
package hu.thesis.cg.core.signature;
