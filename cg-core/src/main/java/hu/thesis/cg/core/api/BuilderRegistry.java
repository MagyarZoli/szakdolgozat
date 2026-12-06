package hu.thesis.cg.core.api;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.TreeMap;

/**
 * A classpath-on elérhető builderek nyilvántartása, azonosító szerint.
 *
 * <p>A builderek a {@link ServiceLoader} segítségével töltődnek be: minden builder-modul a
 * {@code META-INF/services/hu.thesis.cg.core.api.CallGraphBuilder} fájlban jelzi az osztályát.
 * Így a CLI nem függ közvetlenül egyik eszköztől sem; ha egy builder-modul nincs a classpath-on,
 * egyszerűen nem jelenik meg a listában.</p>
 */
public final class BuilderRegistry {

    /** Builderek azonosító szerint, ábécérendben (a {@code cg tools} lista így rendezett). */
    private final Map<String, CallGraphBuilder> builders = new TreeMap<>();

    /**
     * Üres nyilvántartás; a builderek a {@link #register} metódussal vehetők fel.
     * A classpath alapján feltöltött példányhoz a {@link #discover()} használandó.
     */
    public BuilderRegistry() {
    }

    /**
     * A classpath-on található összes builder felderítése és regisztrálása.
     *
     * @return a feltöltött nyilvántartás (üres is lehet)
     * @throws IllegalStateException ha két builder azonos azonosítót használ
     */
    public static BuilderRegistry discover() {
        BuilderRegistry registry = new BuilderRegistry();
        ServiceLoader.load(CallGraphBuilder.class).forEach(registry::register);
        return registry;
    }

    /**
     * Builder kézi regisztrálása (például tesztben).
     *
     * @param builder a regisztrálandó builder
     * @throws IllegalStateException ha már van másik builder ugyanezzel az azonosítóval
     */
    public void register(CallGraphBuilder builder) {
        CallGraphBuilder previous = builders.putIfAbsent(builder.id(), builder);
        if (previous != null && previous != builder) {
            throw new IllegalStateException("Két builder azonos azonosítóval: " + builder.id());
        }
    }

    /**
     * Builder keresése azonosító szerint.
     *
     * @param id a builder azonosítója, például {@code soot}
     * @return a builder, vagy üres {@link Optional}
     */
    public Optional<CallGraphBuilder> find(String id) {
        return Optional.ofNullable(builders.get(id));
    }

    /**
     * Builder keresése azonosító szerint, kötelezően.
     *
     * @param id a builder azonosítója
     * @return a builder
     * @throws BuildException ha nincs ilyen; az üzenet felsorolja az elérhetőket
     */
    public CallGraphBuilder require(String id) throws BuildException {
        return find(id).orElseThrow(() -> new BuildException(
                "Ismeretlen eszköz: '" + id + "'. Elérhető: " + builders.keySet()));
    }

    /**
     * Az összes regisztrált builder azonosító szerinti sorrendben.
     *
     * @return módosíthatatlan nézet
     */
    public Collection<CallGraphBuilder> all() {
        return Collections.unmodifiableCollection(builders.values());
    }
}
