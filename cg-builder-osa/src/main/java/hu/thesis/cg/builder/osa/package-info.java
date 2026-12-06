/**
 * OpenStaticAnalyzer (OSA) alapú gráfépítő: forráskódból, deklarált típus szerinti
 * (névalapú) feloldással.
 *
 * <p>Az OSA külső program (nem Java-könyvtár), ezért ez a modul futtatja, majd a kimeneti
 * fájljait olvassa be.</p>
 *
 * <h2>Osztályok és szerepük</h2>
 * <pre>
 *  OsaCallGraphBuilder ──1.──▶ OsaRunner            OSA futtatása (vagy korábbi eredmény újrahasznosítása)
 *          │          ──2.──▶ OsaMethodCsvReader   csúcsok a &lt;projekt&gt;-Method.csv-ből  → OsaMethod
 *          │          ──3.──▶ OsaCallSource        élek (cserélhető forrás)               → RawCall
 *          ▼
 *      CallGraph
 * </pre>
 *
 * <h2>Beállítások ({@code config/tools.properties})</h2>
 * <table>
 *   <caption>OSA-beállítások</caption>
 *   <tr><th>Kulcs</th><th>Jelentés</th></tr>
 *   <tr><td>{@code osa.home}</td><td>az OSA telepítési könyvtára (kötelező, ha futtatni kell)</td></tr>
 *   <tr><td>{@code osa.command}</td><td>a futtatott parancs sablonja</td></tr>
 *   <tr><td>{@code osa.timeoutMinutes}</td><td>időkorlát percben (alapértelmezés: 120)</td></tr>
 *   <tr><td>{@code osa.reuseResults}</td><td>{@code true}: meglévő {@code -Method.csv} esetén nem fut újra</td></tr>
 *   <tr><td>{@code osa.calls.source}</td><td>az élek forrása: {@code none} vagy {@code csv}</td></tr>
 *   <tr><td>{@code osa.calls.file}</td><td>az él-CSV glob-mintája (alapértelmezés: {@code *-Calls.csv})</td></tr>
 * </table>
 *
 * <p>Az élek pontos OSA-beli forrása még nyitott kérdés, lásd {@code docs/decisions/0003-osa-hivasi-elek.md}.</p>
 */
package hu.thesis.cg.builder.osa;
