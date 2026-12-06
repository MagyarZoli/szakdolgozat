package hu.thesis.cg.core.model;

import java.util.Objects;

/**
 * Irányított hívási él a hívótól a hívottig.
 *
 * <p>Ugyanazon két metódus között több él is lehet, ha a hívás több helyen (sorban) vagy több
 * fajtával történik; a nyers gráfban ezeket megtartjuk, mert a hívási helyek száma is információ.
 * A {@code GraphStatistics} és a későbbi graflet-számlálás csúcspárokra vonja össze őket.</p>
 *
 * <p>Két él akkor egyenlő, ha mind a négy mezőjük megegyezik ({@code record} szemantika),
 * így ugyanaz a hívási hely nem kerül be kétszer.</p>
 *
 * @param sourceId     a hívó csúcs {@link MethodNode#id() azonosítója}; nem lehet {@code null}
 * @param targetId     a hívott csúcs azonosítója; nem lehet {@code null}
 * @param kind         a hívás fajtája; nem lehet {@code null}
 * @param callSiteLine a hívás sora a hívó forrásában, vagy {@code -1}, ha nem ismert
 */
public record CallEdge(String sourceId, String targetId, CallKind kind, int callSiteLine) {

    /**
     * Kompakt konstruktor a kötelező mezők ellenőrzésével.
     *
     * @throws NullPointerException ha a {@code sourceId}, a {@code targetId} vagy a {@code kind} {@code null}
     */
    public CallEdge {
        Objects.requireNonNull(sourceId, "sourceId");
        Objects.requireNonNull(targetId, "targetId");
        Objects.requireNonNull(kind, "kind");
    }

    /**
     * Hurokél-e, azaz közvetlen rekurzió (a metódus önmagát hívja). A K2 kérdésnél fontos,
     * mert a klasszikus graflet-definíció ezeket nem kezeli.
     *
     * @return {@code true}, ha a hívó és a hívott azonos
     */
    public boolean isSelfLoop() {
        return sourceId.equals(targetId);
    }
}
