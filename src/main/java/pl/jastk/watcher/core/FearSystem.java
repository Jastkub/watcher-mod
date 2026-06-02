package pl.jastk.watcher.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import pl.jastk.watcher.entity.WatcherEntity;

public final class FearSystem {
    private FearSystem() {
    }

    public static float get(ServerPlayer player) {
        return 0.0F;  // Fear system disabled - but keep structure for compatibility
    }

    public static void add(ServerPlayer player, float amount) {
        // Fear additions disabled
    }

    public static float hauntFrequencyMultiplier(ServerPlayer player) {
        return 1.0F;
    }

    public static float illusionChanceMultiplier(ServerPlayer player) {
        return 1.0F;
    }

    public static float aggressionMultiplier(ServerPlayer player) {
        return 1.0F;
    }

    public static int scaledCooldown(int baseTicks, ServerPlayer player) {
        return baseTicks;
    }

    public static void onSeeWatcher(ServerPlayer player, WatcherEntity watcher) {
        // Fear increased removed - system disabled
    }

    public static void onHaunt(ServerPlayer player) {
        // Fear increased removed - system disabled
    }

    public static void onHuntStart(ServerPlayer player) {
        // Fear increased removed - system disabled
    }

    public static void remove(Entity player) {
        // Cleanup (no-op now)
    }
}
