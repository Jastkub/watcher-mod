package pl.jastk.watcher.entity;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class WatcherQueries {
    private static final Map<ResourceKey<Level>, WatcherEntity> CACHED_WATCHERS = new HashMap<>();

    private WatcherQueries() {
    }

    public static WatcherEntity getRealWatcher(ServerLevel level) {
        ResourceKey<Level> dim = level.dimension();

        // Check cache
        WatcherEntity cached = CACHED_WATCHERS.get(dim);
        if (cached != null && cached.isAlive() && !cached.isIllusion()) {
            return cached;
        }

        // Cache miss - scan and update
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof WatcherEntity watcher && watcher.isAlive() && !watcher.isIllusion()) {
                CACHED_WATCHERS.put(dim, watcher);
                return watcher;
            }
        }

        CACHED_WATCHERS.remove(dim);
        return null;
    }

    public static boolean hasRealWatcher(ServerLevel level) {
        return getRealWatcher(level) != null;
    }

    public static void onWatcherSpawned(ServerLevel level, WatcherEntity watcher) {
        CACHED_WATCHERS.put(level.dimension(), watcher);
    }

    public static void onWatcherRemoved(ServerLevel level) {
        CACHED_WATCHERS.remove(level.dimension());
    }
}
