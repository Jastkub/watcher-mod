package pl.jastk.watcher.core;

import net.minecraft.server.level.ServerPlayer;

public final class WatcherAngerSystem {
    private WatcherAngerSystem() {
    }

    public static float get(ServerPlayer player) {
        return 0.0F;  // Anger system disabled - but keep structure for compatibility
    }

    public static void add(ServerPlayer player, float amount) {
        // Anger additions disabled
    }

    public static void tick(ServerPlayer player) {
        // Anger tick disabled
    }

    public static float huntChanceMultiplier(ServerPlayer player) {
        return 1.0F;
    }

    public static float aggressionMultiplier(ServerPlayer player) {
        return 1.0F;
    }

    public static void remove(ServerPlayer player) {
        // Cleanup (no-op now)
    }
}
