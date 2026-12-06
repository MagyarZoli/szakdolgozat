package hu.thesis.cg.builder.osa;

import hu.thesis.cg.core.api.BuildException;
import hu.thesis.cg.core.api.BuildRequest;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Az OSA Java-elemzőjének futtatása külső folyamatként.
 *
 * <p>A parancs a {@code osa.command} beállításból jön <b>sablonként</b>, így az OSA kapcsolói
 * kódmódosítás nélkül igazíthatók a telepített verzióhoz. Helyettesíthető változók:</p>
 * <ul>
 *   <li>{@code ${osa.home}}: az OSA telepítési könyvtára;</li>
 *   <li>{@code ${project}}: a projekt neve;</li>
 *   <li>{@code ${input}}: a forráskönyvtár abszolút útvonala;</li>
 *   <li>{@code ${workDir}}: a munkakönyvtár (az OSA kimenete) abszolút útvonala.</li>
 * </ul>
 *
 * <p>A sablont előbb szóközök mentén bontjuk argumentumokra, és csak utána helyettesítünk, így a
 * szóközt tartalmazó útvonalak (például {@code C:/Program Files/...}) is egy argumentumban maradnak.</p>
 *
 * <p>Az OSA kimenete (stdout és stderr együtt) a munkakönyvtár {@value #LOG_FILE} fájljába kerül;
 * hiba esetén ott érdemes keresni az okot.</p>
 */
final class OsaRunner {

    /** A futás naplófájljának neve a munkakönyvtárban. */
    static final String LOG_FILE = "osa.log";

    /** A parancs argumentumai helyettesítés előtt. */
    private final List<String> commandTemplate;
    /** Változónév → érték. */
    private final Map<String, String> variables;
    /** Időkorlát percben. */
    private final long timeoutMinutes;

    /**
     * Futtató létrehozása közvetlenül (tesztekhez); élesben a {@link #from(BuildRequest)} használandó.
     *
     * @param commandTemplate a parancssablon egy szövegben, szóközzel elválasztott argumentumokkal
     * @param variables       a helyettesítendő változók (név {@code ${}} nélkül → érték)
     * @param timeoutMinutes  időkorlát percben
     */
    OsaRunner(String commandTemplate, Map<String, String> variables, long timeoutMinutes) {
        this.commandTemplate = List.of(commandTemplate.trim().split("\\s+"));
        this.variables = Map.copyOf(variables);
        this.timeoutMinutes = timeoutMinutes;
    }

    /**
     * Futtató létrehozása a kérés és a beállítások alapján.
     *
     * @param request a futás paraméterei
     * @return a beállított futtató
     * @throws BuildException ha az {@code osa.command} vagy az {@code osa.home} nincs beállítva
     * @throws NumberFormatException ha az {@code osa.timeoutMinutes} nem szám
     */
    static OsaRunner from(BuildRequest request) throws BuildException {
        var s = request.settings();
        return new OsaRunner(
                s.require("osa.command"),
                Map.of("osa.home", s.require("osa.home"),
                        "project", request.project(),
                        "input", request.input().toAbsolutePath().normalize().toString(),
                        "workDir", request.workDir().toAbsolutePath().normalize().toString()),
                Long.parseLong(s.get("osa.timeoutMinutes").orElse("120")));
    }

    /**
     * A végleges parancs a változók behelyettesítése után.
     *
     * @return az argumentumlista (az első elem a futtatható program)
     */
    List<String> command() {
        List<String> cmd = new ArrayList<>();
        for (String token : commandTemplate) {
            String t = token;
            for (Map.Entry<String, String> v : variables.entrySet()) {
                t = t.replace("${" + v.getKey() + "}", v.getValue());
            }
            cmd.add(t);
        }
        return cmd;
    }

    /**
     * Az OSA futtatása és megvárása.
     *
     * @param workDir a munkakönyvtár; itt fut a folyamat, és ide kerül a napló
     * @throws BuildException ha a program nem indítható, nem nullával tér vissza, túllépi az
     *                        időkorlátot (ilyenkor leállítjuk), vagy a várakozás megszakad
     */
    void run(Path workDir) throws BuildException {
        List<String> cmd = command();
        Path log = workDir.resolve(LOG_FILE);
        try {
            Process p = new ProcessBuilder(cmd)
                    .directory(workDir.toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
            if (!p.waitFor(timeoutMinutes, TimeUnit.MINUTES)) {
                p.destroyForcibly();
                throw new BuildException("Az OSA nem végzett " + timeoutMinutes + " perc alatt. Napló: " + log);
            }
            if (p.exitValue() != 0) {
                throw new BuildException("Az OSA " + p.exitValue() + " kóddal állt le. Napló: " + log);
            }
        } catch (IOException e) {
            throw new BuildException("Az OSA nem indítható: " + String.join(" ", cmd), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BuildException("Az OSA futása megszakadt", e);
        }
    }
}
