package pl.jastk.watcher.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import pl.jastk.watcher.WatcherMod;

/**
 * Custom horror sounds. Place .ogg files in:
 * src/main/resources/assets/watchermod/sounds/
 * See assets/watchermod/SOUNDS_README.md
 */
public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, WatcherMod.MOD_ID);

    public static final RegistryObject<SoundEvent> CHUCKLE = register("chuckle");
    public static final RegistryObject<SoundEvent> BREATH = register("breath");
    public static final RegistryObject<SoundEvent> HEARTBEAT = register("heartbeat");
    public static final RegistryObject<SoundEvent> STATIC_NOISE = register("static_noise");
    public static final RegistryObject<SoundEvent> GLITCH = register("glitch");
    public static final RegistryObject<SoundEvent> JUMPSCARE_SCREAM = register("jumpscare_scream");
    public static final RegistryObject<SoundEvent> HUNT_MUSIC = register("hunt_music");
    public static final RegistryObject<SoundEvent> CHARGE_RUSH = register("charge_rush");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(WatcherMod.MOD_ID, name)));
    }

    public static void register(IEventBus modBus) {
        SOUND_EVENTS.register(modBus);
    }
}
