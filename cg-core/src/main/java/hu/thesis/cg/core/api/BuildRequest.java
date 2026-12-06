package hu.thesis.cg.core.api;

import hu.thesis.cg.core.signature.SignatureStyle;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Egy gráfépítés összes paramétere, egyetlen immutable objektumban.
 *
 * <p>A sok paraméter miatt a {@link #builder()} fluent építővel érdemes létrehozni:</p>
 * <pre>{@code
 * BuildRequest req = BuildRequest.builder()
 *         .bytecode(Path.of("app.jar"))
 *         .classpath(List.of(Path.of("lib/a.jar")))
 *         .strategy(Strategy.CHA)
 *         .project("myproject", "1.2")
 *         .workDir(Path.of("results/_work"))
 *         .build();
 * }</pre>
 *
 * <p>A nem kötelező mezők alapértéket kapnak (lásd a paramétereknél).</p>
 *
 * @param inputKind      a bemenet fajtája; kötelező (a {@code bytecode()} / {@code source()} állítja be)
 * @param input          a bemenet útvonala: {@code .jar}, class-könyvtár vagy forráskönyvtár; kötelező
 * @param classpath      további függőségek (jar-ok, könyvtárak) a típusok feloldásához; üres is lehet
 * @param strategy       a gráfépítési stratégia; kötelező
 * @param scope          a gráf hatóköre; alapértelmezés: {@link Scope#WITH_LIBRARY}
 * @param signatureStyle a csúcsazonosítók stílusa; alapértelmezés: {@link SignatureStyle#DEFAULT}
 * @param project        a projekt neve; alapértelmezés: a bemenet fájl- vagy könyvtárneve {@code .jar} nélkül
 * @param projectVersion a projekt verziója; alapértelmezés: {@code unknown}
 * @param workDir        munkakönyvtár a külső eszközök ideiglenes kimenetének; kötelező
 *                       (a builder létrehozza, ha nem létezik)
 * @param settings       gépenkénti eszközbeállítások; alapértelmezés: üres
 */
public record BuildRequest(
        InputKind inputKind,
        Path input,
        List<Path> classpath,
        Strategy strategy,
        Scope scope,
        SignatureStyle signatureStyle,
        String project,
        String projectVersion,
        Path workDir,
        ToolSettings settings) {

    /**
     * Kompakt konstruktor: ellenőrzi a kötelező mezőket, és kitölti az alapértékeket.
     *
     * @throws NullPointerException ha az {@code inputKind}, az {@code input}, a {@code strategy},
     *                              a {@code workDir} vagy a {@code classpath} {@code null}
     */
    public BuildRequest {
        Objects.requireNonNull(inputKind, "inputKind");
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(strategy, "strategy");
        Objects.requireNonNull(workDir, "workDir");
        classpath = List.copyOf(classpath);
        scope = scope == null ? Scope.WITH_LIBRARY : scope;
        signatureStyle = signatureStyle == null ? SignatureStyle.DEFAULT : signatureStyle;
        settings = settings == null ? ToolSettings.empty() : settings;
        project = project == null || project.isBlank() ? defaultProjectName(input) : project;
        projectVersion = projectVersion == null || projectVersion.isBlank() ? "unknown" : projectVersion;
    }

    /**
     * Alapértelmezett projektnév a bemenet nevéből.
     *
     * @param input a bemenet útvonala
     * @return például {@code app.jar} → {@code app}, {@code .../myproject/src} → {@code src}
     */
    private static String defaultProjectName(Path input) {
        Path name = input.toAbsolutePath().normalize().getFileName();
        String s = name == null ? "project" : name.toString();
        return s.endsWith(".jar") ? s.substring(0, s.length() - 4) : s;
    }

    /**
     * Új, üres építő.
     *
     * @return építő a {@link BuildRequest}-hez
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Fluent építő a {@link BuildRequest}-hez. Minden beállító metódus az építőt adja vissza,
     * így a hívások láncolhatók; a {@link #build()} hozza létre a kérést.
     */
    public static final class Builder {
        // A mezők jelentése megegyezik a BuildRequest azonos nevű komponensével;
        // a még be nem állított mező null (illetve üres lista), az alapértéket a build() tölti ki.

        /** Lásd {@link BuildRequest#inputKind()}. */
        private InputKind inputKind;
        /** Lásd {@link BuildRequest#input()}. */
        private Path input;
        /** Lásd {@link BuildRequest#classpath()}; gyűjtő lista. */
        private final List<Path> classpath = new ArrayList<>();
        /** Lásd {@link BuildRequest#strategy()}. */
        private Strategy strategy;
        /** Lásd {@link BuildRequest#scope()}. */
        private Scope scope;
        /** Lásd {@link BuildRequest#signatureStyle()}. */
        private SignatureStyle signatureStyle;
        /** Lásd {@link BuildRequest#project()}. */
        private String project;
        /** Lásd {@link BuildRequest#projectVersion()}. */
        private String projectVersion;
        /** Lásd {@link BuildRequest#workDir()}. */
        private Path workDir;
        /** Lásd {@link BuildRequest#settings()}. */
        private ToolSettings settings;

        /** Csak a {@link BuildRequest#builder()} hozhatja létre. */
        private Builder() {
        }

        /**
         * Bájtkód bemenet beállítása ({@link InputKind#BYTECODE}).
         *
         * @param path {@code .jar} fájl vagy class-könyvtár
         * @return ez az építő
         */
        public Builder bytecode(Path path) {
            this.inputKind = InputKind.BYTECODE;
            this.input = path;
            return this;
        }

        /**
         * Forráskód bemenet beállítása ({@link InputKind#SOURCE}).
         *
         * @param path a forráskönyvtár
         * @return ez az építő
         */
        public Builder source(Path path) {
            this.inputKind = InputKind.SOURCE;
            this.input = path;
            return this;
        }

        /**
         * Függőségek hozzáadása; többször hívva bővíti a listát.
         *
         * @param entries jar-ok vagy könyvtárak
         * @return ez az építő
         */
        public Builder classpath(List<Path> entries) {
            this.classpath.addAll(entries);
            return this;
        }

        /**
         * A gráfépítési stratégia beállítása (kötelező).
         *
         * @param strategy a gráfépítési stratégia
         * @return ez az építő
         */
        public Builder strategy(Strategy strategy) {
            this.strategy = strategy;
            return this;
        }

        /**
         * A gráf hatókörének beállítása.
         *
         * @param scope a gráf hatóköre; {@code null} esetén az alapérték
         * @return ez az építő
         */
        public Builder scope(Scope scope) {
            this.scope = scope;
            return this;
        }

        /**
         * A csúcsazonosítók stílusának beállítása.
         *
         * @param style a csúcsazonosítók stílusa; {@code null} esetén az alapérték
         * @return ez az építő
         */
        public Builder signatureStyle(SignatureStyle style) {
            this.signatureStyle = style;
            return this;
        }

        /**
         * A projekt nevének és verziójának beállítása (a kimenet útvonalában és a metaadatokban jelenik meg).
         *
         * @param project a projekt neve; {@code null} vagy üres esetén a bemenet nevéből
         * @param version a projekt verziója; {@code null} vagy üres esetén {@code unknown}
         * @return ez az építő
         */
        public Builder project(String project, String version) {
            this.project = project;
            this.projectVersion = version;
            return this;
        }

        /**
         * A munkakönyvtár beállítása (kötelező).
         *
         * @param workDir munkakönyvtár a külső eszközök kimenetének
         * @return ez az építő
         */
        public Builder workDir(Path workDir) {
            this.workDir = workDir;
            return this;
        }

        /**
         * Az eszközbeállítások megadása.
         *
         * @param settings gépenkénti beállítások; {@code null} esetén üres
         * @return ez az építő
         */
        public Builder settings(ToolSettings settings) {
            this.settings = settings;
            return this;
        }

        /**
         * A kérés létrehozása. Az építő ezután is használható (például módosított másolathoz).
         *
         * @return az új kérés
         * @throws NullPointerException ha valamelyik kötelező mező nincs beállítva
         */
        public BuildRequest build() {
            return new BuildRequest(inputKind, input, classpath, strategy, scope, signatureStyle,
                    project, projectVersion, workDir, settings);
        }
    }
}
