/**
 * A gráfok kiírása és visszaolvasása az egységes kimeneti formátumban.
 *
 * <ul>
 *   <li>{@link hu.thesis.cg.core.io.GraphWriter} / {@link hu.thesis.cg.core.io.GraphReader}:
 *       formátumfüggetlen interfészek;</li>
 *   <li>{@link hu.thesis.cg.core.io.CsvGraphFormat}: a jelenlegi formátum
 *       ({@code nodes.csv}, {@code edges.csv}, {@code meta.json});</li>
 *   <li>{@link hu.thesis.cg.core.io.Csv}, {@link hu.thesis.cg.core.io.FlatJson}: minimális,
 *       függőség nélküli segédosztályok.</li>
 * </ul>
 *
 * <p>A formátum Pythonból közvetlenül olvasható ({@code pandas.read_csv}), ez köti össze a Java és
 * a Python oldalt.</p>
 */
package hu.thesis.cg.core.io;
