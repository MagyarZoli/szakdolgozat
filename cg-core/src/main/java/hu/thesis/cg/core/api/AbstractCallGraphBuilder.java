package hu.thesis.cg.core.api;

import hu.thesis.cg.core.model.CallGraph;
import hu.thesis.cg.core.model.GraphMetadata;
import hu.thesis.cg.core.model.NodeFactory;

import java.nio.file.Files;
import java.time.Instant;

/**
 * Közös alaposztály a builderekhez (sablonmetódus minta).
 *
 * <p>A {@link #build(BuildRequest)} {@code final}, és minden eszköznél ugyanígy fut:</p>
 * <ol>
 *   <li>{@link #validate}: a kérés ellenőrzése (stratégia, bemenetfajta, létezik-e a bemenet);</li>
 *   <li>üres {@link CallGraph} létrehozása a metaadatokkal, a munkakönyvtár létrehozása;</li>
 *   <li>{@link #populate}: az eszközspecifikus rész, ezt kell az alosztálynak megírnia;</li>
 *   <li>a mért futásidő beírása a metaadatokba.</li>
 * </ol>
 *
 * <p>Az alosztályban a csúcsokat a {@link #nodeFactory(BuildRequest)} gyárával kell létrehozni,
 * hogy az azonosítók és a jelzők minden eszköznél egységesek legyenek.</p>
 *
 * <p>Példa egy minimális alosztályra:</p>
 * <pre>{@code
 * public final class MyBuilder extends AbstractCallGraphBuilder {
 *     public String id() { return "my"; }
 *     ...
 *     protected void populate(BuildRequest req, CallGraph graph) {
 *         NodeFactory f = nodeFactory(req);
 *         MethodNode a = graph.addNode(f.create(sigA, "A.java", 3, Set.of()));
 *         MethodNode b = graph.addNode(f.create(sigB, "B.java", 7, Set.of()));
 *         graph.addEdge(new CallEdge(a.id(), b.id(), CallKind.STATIC, 5));
 *     }
 * }
 * }</pre>
 */
public abstract class AbstractCallGraphBuilder implements CallGraphBuilder {

    /**
     * Csak az alosztályok hívhatják. Az alosztálynak paraméter nélküli publikus konstruktor kell
     * (a {@link java.util.ServiceLoader} miatt).
     */
    protected AbstractCallGraphBuilder() {
    }

    /**
     * {@inheritDoc}
     *
     * <p>A {@link BuildException}-ön kívüli kivételeket (például az eszköz futásidejű hibáit)
     * {@link BuildException}-be csomagolja, így a hívónak csak egyféle kivételt kell kezelnie.</p>
     */
    @Override
    public final CallGraph build(BuildRequest request) throws BuildException {
        validate(request);
        GraphMetadata meta = new GraphMetadata(id(), toolVersion(), request.strategy(), request.inputKind(),
                request.input().toAbsolutePath().normalize().toString(), request.scope(),
                request.signatureStyle(), request.project(), request.projectVersion(), Instant.now(), 0);
        CallGraph graph = new CallGraph(meta);

        long start = System.nanoTime();
        try {
            Files.createDirectories(request.workDir());
            populate(request, graph);
        } catch (BuildException e) {
            throw e;
        } catch (Exception e) {
            throw new BuildException(id() + ": a gráfépítés nem sikerült: " + e.getMessage(), e);
        }
        long millis = (System.nanoTime() - start) / 1_000_000;
        return graph.withMetadata(meta.withBuildMillis(millis));
    }

    /**
     * Az eszközspecifikus rész: a kérés alapján feltölti a gráfot csúcsokkal és élekkel.
     *
     * <p>Hívásakor a kérés már ellenőrzött, és a munkakönyvtár létezik.</p>
     *
     * @param request a futás paraméterei
     * @param graph   az üres gráf, ezt kell feltölteni
     * @throws Exception bármilyen hiba; a {@link #build} {@link BuildException}-be csomagolja.
     *                   Felhasználónak szóló üzenethez közvetlenül {@link BuildException}-t érdemes dobni
     */
    protected abstract void populate(BuildRequest request, CallGraph graph) throws Exception;

    /**
     * A kérés általános ellenőrzése a gráfépítés előtt.
     *
     * <p>Az alosztály felüldefiniálhatja további ellenőrzésekhez; ilyenkor a {@code super.validate}
     * hívása kötelező.</p>
     *
     * @param request a futás paraméterei
     * @throws BuildException ha a stratégia vagy a bemenetfajta nem támogatott, vagy a bemenet nem
     *                        létezik; az üzenet megmondja a helyes használatot
     */
    protected void validate(BuildRequest request) throws BuildException {
        if (!supportedStrategies().contains(request.strategy())) {
            throw new BuildException(id() + " nem támogatja a(z) " + request.strategy()
                    + " stratégiát. Támogatott: " + supportedStrategies());
        }
        if (!supportedInputs().contains(request.inputKind())) {
            throw new BuildException(id() + " nem fogad " + request.inputKind() + " bemenetet. Támogatott: "
                    + supportedInputs() + " (használd a "
                    + (request.inputKind() == InputKind.SOURCE ? "--bytecode" : "--source") + " kapcsolót)");
        }
        if (!Files.exists(request.input())) {
            throw new BuildException("A bemenet nem létezik: " + request.input());
        }
    }

    /**
     * A kérés azonosítóstílusához tartozó csúcsgyár.
     *
     * @param request a futás paraméterei
     * @return új {@link NodeFactory} a kérés {@code signatureStyle}-jával
     */
    protected static NodeFactory nodeFactory(BuildRequest request) {
        return new NodeFactory(request.signatureStyle());
    }
}
