package pl.jastk.watcher.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import pl.jastk.watcher.entity.WatcherEntity;
import pl.jastk.watcher.network.WatcherNetwork;

public final class FearSystem {
    private static final Map<UUID, Float> FEAR = new HashMap<>();
    private static final float MAX_FEAR = 100.0F;
    private static final float DECAY_PER_TICK = 0.015F;

    private FearSystem() {
    }

    public static float get(ServerPlayer player) {
        return FEAR.getOrDefault(player.getUUID(), 0.0F);
    }

    public static void add(ServerPlayer player, float amount) {
        float next = Math.min(MAX_FEAR, get(player) + amount);
        FEAR.put(player.getUUID(), next);
        sync(player);
    }

    public static void tickDecay(ServerPlayer player) {
        float current = get(player);
        if (current <= 0.0F) {
            return;
        }
        FEAR.put(player.getUUID(), Math.max(0.0F, current - DECAY_PER_TICK));
    }

    public static void onSeeWatcher(ServerPlayer player, WatcherEntity watcher) {
        if (watcher.isIllusion()) {
            add(player, 0.35F);
        } else {
            add(player, 0.55F);
        }
    }

    public static void onHaunt(ServerPlayer player) {
        add(player, 1.2F);
    }

    public static void onHuntStart(ServerPlayer player) {
        add(player, 8.0F);
    }

    public static float hauntFrequencyMultiplier(ServerPlayer player) {
        return 1.0F + get(player) / 45.0F;
    }

    public static float illusionChanceMultiplier(ServerPlayer player) {
        return 1.0F + get(player) / 55.0F;
    }

    public static float aggressionMultiplier(ServerPlayer player) {
        return 1.0F + get(player) / 70.0F;
    }

    public static int scaledCooldown(int baseTicks, @javax.annotation.Nullable ServerPlayer player) {
        if (player == null) {
            return baseTicks;
        }
        return Math.max(20, (int) (baseTicks / hauntFrequencyMultiplier(player)));
    }

    public static void sync(ServerPlayer player) {
        WatcherNetwork.syncHorror(
                player,
                (int) get(player),
                (int) WatcherAngerSystem.get(player),
                HuntTimerSystem.getTicksRemaining(player),
                HuntTimerSystem.getPhase(player),
                HuntTimerSystem.isActive(player),
                false,
                HuntTimerSystem.getWorldMute(player)
        );
    }

    public static void remove(Entity player) {
        if (player instanceof ServerPlayer serverPlayer) {
            FEAR.remove(serverPlayer.getUUID());
        }
    }
}
