package pl.jastk.watcher.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class WatcherQueries {
    private WatcherQueries() {
    }

    public static WatcherEntity getRealWatcher(ServerLevel level) {
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof WatcherEntity watcher && watcher.isAlive() && !watcher.isIllusion()) {
                return watcher;
            }
        }
        return null;
    }

    public static boolean hasRealWatcher(ServerLevel level) {
        return getRealWatcher(level) != null;
    }
}
