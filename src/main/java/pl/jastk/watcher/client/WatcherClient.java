package pl.jastk.watcher.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import pl.jastk.watcher.WatcherMod;
import pl.jastk.watcher.client.model.WatcherModel;
import pl.jastk.watcher.client.renderer.WatcherRenderer;

@Mod.EventBusSubscriber(modid = WatcherMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class WatcherClient {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WatcherMod.WATCHER.get(), WatcherRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(WatcherModel.LAYER_LOCATION, WatcherModel::createBodyLayer);
    }
}
