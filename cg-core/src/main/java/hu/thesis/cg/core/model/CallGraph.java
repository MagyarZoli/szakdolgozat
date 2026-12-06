package hu.thesis.cg.core.model;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Eszközfüggetlen hívási gráf: csúcsok, élek és az előállítás metaadatai.
 *
 * <p>Tulajdonságok:</p>
 * <ul>
 *   <li><b>Konzisztens:</b> él csak létező csúcsok között vehető fel ({@link #addEdge}).</li>
 *   <li><b>Determinisztikus:</b> a beszúrási sorrendet megtartja, így ugyanarra a bemenetre a
 *       kimeneti fájlok sorrendje is azonos, és két futás eredménye diffelhető.</li>
 *   <li><b>Kívülről csak olvasható:</b> a {@link #nodes()} és az {@link #edges()} módosíthatatlan nézetet ad.</li>
 * </ul>
 *
 * <p>Az osztály nem szálbiztos az építés alatt; a felépített gráf olvasása viszont több szálból
 * is biztonságos, ha közben senki nem módosítja.</p>
 */
public final class CallGraph {

    /** Az előállítás körülményei. */
    private final GraphMetadata metadata;
    /** Csúcsok azonosító szerint, beszúrási sorrendben. */
    private final Map<String, MethodNode> nodes = new LinkedHashMap<>();
    /** Élek beszúrási sorrendben, ismétlődés nélkül. */
    private final Set<CallEdge> edges = new LinkedHashSet<>();

    /**
     * Üres gráf létrehozása.
     *
     * @param metadata az előállítás körülményei; nem lehet {@code null}
     * @throws NullPointerException ha a {@code metadata} {@code null}
     */
    public CallGraph(GraphMetadata metadata) {
        this.metadata = Objects.requireNonNull(metadata, "metadata");
    }

    /**
     * Az előállítás körülményei.
     *
     * @return a metaadatok (immutable)
     */
    public GraphMetadata metadata() {
        return metadata;
    }

    /**
     * Csúcs felvétele.
     *
     * <p>Ha már létezik azonos azonosítójú csúcs, nem írja felül: az első előfordulás marad.
     * Így a builderek nyugodtan hívhatják többször ugyanarra a metódusra (például hívóként és hívottként is).</p>
     *
     * @param node a felveendő csúcs
     * @return a gráfban ténylegesen tárolt csúcs: az új, vagy a korábban felvett azonos azonosítójú.
     *         Az éleket mindig ennek az {@code id}-jával kell létrehozni
     */
    public MethodNode addNode(MethodNode node) {
        return nodes.putIfAbsent(node.id(), node) == null ? node : nodes.get(node.id());
    }

    /**
     * Él felvétele.
     *
     * @param edge a felveendő él; mindkét végpontja már csúcs kell legyen
     * @return {@code true}, ha új él került be; {@code false}, ha pontosan ez az él már szerepelt
     * @throws IllegalStateException ha valamelyik végpont nem csúcs. Ez builder-hibára utal,
     *                               ezért nem csendben hagyjuk ki
     */
    public boolean addEdge(CallEdge edge) {
        if (!nodes.containsKey(edge.sourceId()) || !nodes.containsKey(edge.targetId())) {
            throw new IllegalStateException("Az él végpontja nem csúcs: " + edge);
        }
        return edges.add(edge);
    }

    /**
     * Csúcs keresése azonosító szerint.
     *
     * @param id a csúcs azonosítója
     * @return a csúcs, vagy üres {@link Optional}, ha nincs ilyen
     */
    public Optional<MethodNode> node(String id) {
        return Optional.ofNullable(nodes.get(id));
    }

    /**
     * Az összes csúcs beszúrási sorrendben.
     *
     * @return módosíthatatlan nézet (a gráf későbbi bővülése látszik benne)
     */
    public Collection<MethodNode> nodes() {
        return Collections.unmodifiableCollection(nodes.values());
    }

    /**
     * Az összes él beszúrási sorrendben.
     *
     * @return módosíthatatlan nézet
     */
    public Set<CallEdge> edges() {
        return Collections.unmodifiableSet(edges);
    }

    /**
     * A csúcsok száma.
     *
     * @return a csúcsok száma
     */
    public int nodeCount() {
        return nodes.size();
    }

    /**
     * Az élek (hívási helyek) száma; az azonos csúcspár közötti többszörös élek külön számítanak.
     *
     * @return az élek száma
     */
    public int edgeCount() {
        return edges.size();
    }

    /**
     * Másolat új metaadatokkal; a csúcsok és élek ugyanazok (a {@code record}-ok immutable-ek,
     * ezért elég sekély másolat).
     *
     * @param newMetadata az új metaadatok
     * @return új gráf ugyanazokkal a csúcsokkal és élekkel
     */
    public CallGraph withMetadata(GraphMetadata newMetadata) {
        CallGraph copy = new CallGraph(newMetadata);
        copy.nodes.putAll(nodes);
        copy.edges.addAll(edges);
        return copy;
    }
}
