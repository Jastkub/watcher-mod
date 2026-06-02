package pl.jastk.watcher;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import pl.jastk.watcher.entity.WatcherEntity;
import pl.jastk.watcher.network.WatcherNetwork;
import pl.jastk.watcher.registry.ModSounds;

@Mod(WatcherMod.MOD_ID)
public class WatcherMod {
    public static final String MOD_ID = "watchermod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<EntityType<WatcherEntity>> WATCHER = ENTITIES.register("watcher",
            () -> EntityType.Builder.of(WatcherEntity::new, MobCategory.MONSTER)
                    .sized(0.85F, 3.5F)
                    .clientTrackingRange(96)
                    .updateInterval(2)
                    .fireImmune()
                    .build("watcher"));

    public static final RegistryObject<Item> WATCHER_SPAWN_EGG = ITEMS.register("watcher_spawn_egg",
            () -> new ForgeSpawnEggItem(() -> (EntityType<? extends Mob>) WATCHER.get(), 0x08090d, 0x9b111e, new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> WATCHER_TAB = CREATIVE_TABS.register("watcher_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.watchermod.watcher_tab"))
                    .icon(() -> WATCHER_SPAWN_EGG.get().getDefaultInstance())
                    .displayItems((parameters, output) -> output.accept(WATCHER_SPAWN_EGG.get()))
                    .build());

    public WatcherMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        CREATIVE_TABS.register(modBus);
        ModSounds.register(modBus);

        modBus.addListener(this::registerAttributes);
        WatcherNetwork.register();
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(WATCHER.get(), WatcherEntity.createAttributes().build());
    }
}
