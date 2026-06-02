package pl.jastk.watcher.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.registries.RegistryObject;
import pl.jastk.watcher.entity.WatcherEntity;

public final class SoundUtil {
    private SoundUtil() {
    }

    public static void playHorror(ServerLevel level, BlockPos pos, RegistryObject<SoundEvent> custom, SoundEvent fallback, float volume, float pitch) {
        SoundEvent sound = custom.isPresent() ? custom.get() : fallback;
        level.playSound(null, pos, sound, SoundSource.HOSTILE, volume, pitch);
    }

    public static void playWatcher(ServerLevel level, WatcherEntity watcher, RegistryObject<SoundEvent> custom, SoundEvent fallback, float volume, float pitch) {
        level.playSound(null, watcher.blockPosition(), custom.isPresent() ? custom.get() : fallback, watcher.getSoundSource(), volume, pitch);
    }
}
