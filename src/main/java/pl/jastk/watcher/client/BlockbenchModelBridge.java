package pl.jastk.watcher.client;

/**
 * Hook for a future Blockbench / GeckoLib custom model.
 * <p>
 * Workflow:
 * 1. Model in Blockbench (GeckoLib plugin or export Java entity model).
 * 2. Place files under {@code assets/watchermod/geo/watcher.geo.json} and texture.
 * 3. Set {@link #USE_CUSTOM_GEO_MODEL} to true and replace {@link pl.jastk.watcher.client.renderer.WatcherRenderer}
 *    with an animated renderer.
 * <p>
 * Until then {@link pl.jastk.watcher.client.model.WatcherModel} provides a procedural tall horror silhouette.
 */
public final class BlockbenchModelBridge {
    public static final boolean USE_CUSTOM_GEO_MODEL = false;
    public static final String GEO_MODEL_PATH = "geo/watcher.geo.json";
    public static final String GEO_ANIMATION_PATH = "animations/watcher.animation.json";

    private BlockbenchModelBridge() {
    }
}
