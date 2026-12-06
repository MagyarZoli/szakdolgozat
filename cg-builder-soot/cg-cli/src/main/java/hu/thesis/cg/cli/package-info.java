/**
 * A {@code cg} parancssori felület (picocli).
 *
 * <h2>Felépítés</h2>
 * <ul>
 *   <li>{@link hu.thesis.cg.cli.CgCli}: a gyökérparancs és a belépési pont ({@code main});
 *       a közös beállításokat (konfigurációs könyvtár) adja az alparancsoknak;</li>
 *   <li>{@code ToolsCommand} ({@code cg tools}): az elérhető gráfépítők listája;</li>
 *   <li>{@code BuildCommand} ({@code cg build}): gráf előállítása egységes formátumba;</li>
 *   <li>{@code StatsCommand} ({@code cg stats}): gráfstatisztikák, több gráf egymás mellett;</li>
 *   <li>{@code StatsPrinter}: a statisztikák táblázatos kiírása (a {@code build} és a {@code stats} közös része);</li>
 *   <li>{@code MatchCommand} ({@code cg match}): gráfcsúcsok párosítása az adathalmaz metódusaival;</li>
 *   <li>{@code CompareCommand} ({@code cg compare}): két gráf összevetése (csúcsok és élek);</li>
 *   <li>{@code MatchPrinter}: a párosítási összesítés kiírása (a {@code match} és a {@code compare} közös része).</li>
 * </ul>
 *
 * <h2>Kilépési kódok</h2>
 * <table>
 *   <caption>Kilépési kódok</caption>
 *   <tr><th>Kód</th><th>Jelentés</th></tr>
 *   <tr><td>0</td><td>siker</td></tr>
 *   <tr><td>1</td><td>a művelet nem sikerült (például {@link hu.thesis.cg.core.api.BuildException}); az ok a hibakimeneten</td></tr>
 *   <tr><td>2</td><td>hibás paraméterezés (picocli): hiányzó vagy ütköző kapcsoló</td></tr>
 * </table>
 *
 * <p>Új alparancs: új {@code @Command} osztály {@code Callable<Integer>} megvalósítással, majd
 * felvétele a {@link hu.thesis.cg.cli.CgCli} {@code subcommands} listájába.</p>
 *
 * <p>A CLI a gráfépítőket nem ismeri név szerint: a {@link hu.thesis.cg.core.api.BuilderRegistry}
 * futásidőben találja meg őket. Ezért a builder-modulok a {@code pom.xml}-ben csak {@code runtime}
 * függőségek.</p>
 */
package hu.thesis.cg.cli;
