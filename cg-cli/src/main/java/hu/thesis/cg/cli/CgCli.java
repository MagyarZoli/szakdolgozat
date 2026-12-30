package hu.thesis.cg.cli;

import hu.thesis.cg.core.api.BuilderRegistry;
import hu.thesis.cg.core.api.ToolSettings;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.nio.file.Path;

/**
 * A {@code cg} gyökérparancs és a program belépési pontja.
 *
 * <p>Maga nem végez munkát, csak összefogja az alparancsokat, és a közös beállításokat
 * (konfigurációs könyvtár, builder-nyilvántartás) adja nekik. Az alparancsok a picocli
 * {@code @ParentCommand} annotációjával érik el ezt az objektumot.</p>
 *
 * <p>Futtatás: {@code java -jar cg-cli/target/cg.jar <alparancs> [kapcsolók]}.</p>
 */
@Command(name = "cg",
        mixinStandardHelpOptions = true,
        version = "cg 0.1.0",
        description = "Java hívási gráfok egységes előállítása és vizsgálata.",
        footer = {"",
                "Példák:",
                "  cg tools",
                "  cg build -t soot --bytecode app.jar -p proj --project-version 1.0",
                "  cg build -t osa  --source src/main/java -p proj --project-version 1.0",
                "  cg stats results/graphs/proj/1.0/osa-declared_type \\",
                "           results/graphs/proj/1.0/soot-cha",
                "  cg match results/graphs/proj/1.0/soot-cha \\",
                "           --dataset data/dataset/proj-1.0-Method.csv",
                "  cg compare results/graphs/proj/1.0/osa-declared_type \\",
                "             results/graphs/proj/1.0/soot-cha",
                "",
                "Részletek egy parancshoz: cg <parancs> --help"},
        subcommands = {ToolsCommand.class, BuildCommand.class, StatsCommand.class, MatchCommand.class,
                CompareCommand.class, CatalogCommand.class, CommandLine.HelpCommand.class})
public final class CgCli implements Runnable {

    /**
     * Az eszközbeállításokat tartalmazó könyvtár; minden alparancsra érvényes
     * ({@code scope = INHERIT}), így az alparancs után is megadható.
     */
    @Option(names = "--config-dir", defaultValue = "config", scope = CommandLine.ScopeType.INHERIT,
            paramLabel = "KÖNYVTÁR",
            description = "Az eszközbeállításokat (tools.properties, tools.local.properties) tartalmazó"
                    + " könyvtár (alapértelmezés: ${DEFAULT-VALUE}).")
    Path configDir;

    /** A picocli által befecskendezett parancsleírás (a súgó kiírásához). */
    @CommandLine.Spec
    CommandLine.Model.CommandSpec spec;

    /** A picocli példányosítja. */
    public CgCli() {
    }

    /**
     * Belépési pont: lefuttatja a parancsot, és a kilépési kóddal kilép.
     *
     * @param args a parancssori argumentumok
     */
    public static void main(String[] args) {
        System.exit(newCommandLine().execute(args));
    }

    /**
     * A beállított picocli {@link CommandLine} objektum. Külön metódus, hogy a tesztek is
     * pontosan így építsék fel (a {@code main} {@code System.exit}-je nélkül).
     *
     * <p>Beállítás: az enum értékek kis- és nagybetűtől függetlenül adhatók meg
     * ({@code --strategy cha} = {@code --strategy CHA}).</p>
     *
     * @return új, futtatható parancsobjektum
     */
    public static CommandLine newCommandLine() {
        return new CommandLine(new CgCli()).setCaseInsensitiveEnumValuesAllowed(true);
    }

    /** Alparancs nélküli hívás: a súgót írja ki. */
    @Override
    public void run() {
        spec.commandLine().usage(System.out);
    }

    /**
     * Az eszközbeállítások betöltése a {@code --config-dir} könyvtárból.
     *
     * @return a betöltött beállítások (üres, ha a könyvtár nem létezik)
     * @throws IOException ha egy beállításfájl létezik, de nem olvasható
     */
    ToolSettings settings() throws IOException {
        return ToolSettings.load(configDir);
    }

    /**
     * A classpath-on elérhető gráfépítők.
     *
     * @return új nyilvántartás a felderített builderekkel
     */
    BuilderRegistry registry() {
        return BuilderRegistry.discover();
    }
}
