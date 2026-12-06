package hu.thesis.cg.cli;

import hu.thesis.cg.core.api.CallGraphBuilder;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

import java.util.concurrent.Callable;
import java.util.stream.Collectors;

/**
 * {@code cg tools}: az elérhető gráfépítők listája a támogatott bemenetekkel és stratégiákkal.
 *
 * <p>Kimenet például:</p>
 * <pre>
 * ESZKÖZ   BEMENET      STRATÉGIA              LEÍRÁS
 * osa      SOURCE       DECLARED_TYPE          OpenStaticAnalyzer, ...
 * soot     BYTECODE     CHA                    Soot, ...
 * </pre>
 *
 * <p>Hasznos ellenőrzésre is: ha egy builder hiányzik a listából, a modulja nincs a
 * classpath-on, vagy hiányzik a {@code META-INF/services} bejegyzése.</p>
 */
@Command(name = "tools", mixinStandardHelpOptions = true, description = "Az elérhető gráfépítő eszközök listája (bemenet, stratégia).")
final class ToolsCommand implements Callable<Integer> {

    /** A gyökérparancs (a builder-nyilvántartás eléréséhez). */
    @ParentCommand
    CgCli parent;

    /** A picocli példányosítja. */
    ToolsCommand() {
    }

    /**
     * A lista kiírása.
     *
     * @return 0, ha van legalább egy builder; 1, ha egy sincs
     */
    @Override
    public Integer call() {
        var builders = parent.registry().all();
        if (builders.isEmpty()) {
            System.out.println("Nincs elérhető builder a classpath-on.");
            return 1;
        }
        System.out.printf("%-8s %-12s %-22s %s%n", "ESZKÖZ", "BEMENET", "STRATÉGIA", "LEÍRÁS");
        for (CallGraphBuilder b : builders) {
            System.out.printf("%-8s %-12s %-22s %s%n",
                    b.id(),
                    b.supportedInputs().stream().map(Enum::name).collect(Collectors.joining(",")),
                    b.supportedStrategies().stream().map(Enum::name).collect(Collectors.joining(",")),
                    b.description());
        }
        return 0;
    }
}
