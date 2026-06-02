package pl.jastk.watcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import pl.jastk.watcher.WatcherMod;
import pl.jastk.watcher.client.model.WatcherModel;
import pl.jastk.watcher.entity.WatcherEntity;

public class WatcherRenderer extends MobRenderer<WatcherEntity, WatcherModel<WatcherEntity>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(WatcherMod.MOD_ID, "textures/entity/watcher.png");
    /** Dedicated emissive eye texture; falls back to main texture until you add watcher_eyes.png */
    private static final ResourceLocation EYES_TEXTURE = new ResourceLocation(WatcherMod.MOD_ID, "textures/entity/watcher_eyes.png");

    public WatcherRenderer(EntityRendererProvider.Context context) {
        super(context, new WatcherModel<>(context.bakeLayer(WatcherModel.LAYER_LOCATION)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(WatcherEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(WatcherEntity entity, PoseStack poseStack, float partialTick) {
        float heightScale = 1.12F;
        float tp = entity.getTeleportAnimTicks() > 0 ? Mth.sin((entity.getTeleportAnimTicks() + partialTick) * 0.6F) * 0.06F : 0.0F;
        float charge = entity.isChargingVisual() ? 0.08F : 0.0F;
        poseStack.scale(1.0F + tp, heightScale + charge, 1.0F + tp);
    }

    @Override
    public void render(WatcherEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.getTeleportAnimTicks() > 0) {
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin((entity.tickCount + partialTicks) * 0.8F) * 4.0F));
        }
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        renderGlowingEyes(entity, poseStack, buffer, packedLight);
    }

    private void renderGlowingEyes(WatcherEntity entity, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        VertexConsumer eyeConsumer = buffer.getBuffer(RenderType.eyes(EYES_TEXTURE));
        int overlay = OverlayTexture.NO_OVERLAY;
        int light = 15728880;
        this.model.renderEyes(entity, poseStack, eyeConsumer, light, overlay);
    }
}
