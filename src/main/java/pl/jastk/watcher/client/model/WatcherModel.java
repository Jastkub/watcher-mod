package pl.jastk.watcher.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import pl.jastk.watcher.WatcherMod;
import pl.jastk.watcher.client.animation.WatcherAnimationState;
import pl.jastk.watcher.entity.WatcherEntity;

/**
 * Procedural horror silhouette (tall, long arms, lean). Replace via {@link pl.jastk.watcher.client.BlockbenchModelBridge}.
 */
public class WatcherModel<T extends WatcherEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(WatcherMod.MOD_ID, "watcher"), "main");
    public static final ModelLayerLocation EYES_LAYER =
            new ModelLayerLocation(new ResourceLocation(WatcherMod.MOD_ID, "watcher"), "eyes");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart eyes;

    public WatcherModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.leftArm = this.body.getChild("left_arm");
        this.rightArm = this.body.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
        this.eyes = this.head.getChild("eyes");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -28.0F, -3.5F, 11.0F, 30.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.12F, 0.0F, 0.0F));

        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 9.0F, 9.0F),
                PartPose.offset(0.0F, -28.0F, 0.0F));

        head.addOrReplaceChild("eyes",
                CubeListBuilder.create()
                        .texOffs(40, 38).addBox(-3.5F, -6.5F, -4.6F, 7.0F, 2.0F, 0.0F),
                PartPose.ZERO);

        body.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(32, 0).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 28.0F, 4.0F),
                PartPose.offsetAndRotation(7.0F, -26.0F, 0.0F, 0.15F, 0.0F, -0.18F));

        body.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(32, 0).mirror().addBox(-1.5F, -2.0F, -2.0F, 3.0F, 28.0F, 4.0F),
                PartPose.offsetAndRotation(-7.0F, -26.0F, 0.0F, 0.15F, 0.0F, 0.18F));

        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(48, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 14.0F, 4.0F),
                PartPose.offset(2.4F, 10.0F, 0.0F));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(48, 0).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 14.0F, 4.0F),
                PartPose.offset(-2.4F, 10.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    public void renderEyes(T entity, PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay) {
        this.eyes.render(poseStack, vertexConsumer, packedLight, packedOverlay);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);

        float idle = ageInTicks * 0.06F;
        float sway = Mth.sin(idle) * 0.04F;
        float twitch = Mth.sin(ageInTicks * 0.9F) * 0.02F;

        this.body.xRot = 0.12F + sway;
        this.body.zRot = twitch * 0.5F;
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD + Mth.sin(idle * 1.3F) * 0.08F;

        WatcherAnimationState state = entity.getAnimationState();
        if (entity.isChargingVisual() || state == WatcherAnimationState.CHARGE) {
            this.body.xRot += 0.35F;
            this.leftArm.xRot = -1.2F;
            this.rightArm.xRot = -1.2F;
            this.leftLeg.xRot = 0.5F;
            this.rightLeg.xRot = -0.35F;
        } else if (state == WatcherAnimationState.TELEPORT || entity.getTeleportAnimTicks() > 0) {
            float tp = entity.getTeleportAnimTicks() / 12.0F;
            this.body.xRot += 0.25F * tp;
            this.leftArm.zRot = -0.5F * tp;
            this.rightArm.zRot = 0.5F * tp;
        } else if (state == WatcherAnimationState.HEAD_TILT) {
            this.head.zRot = 0.35F;
            this.head.xRot += 0.2F;
        } else {
            this.leftLeg.xRot = Mth.cos(limbSwing * 0.45F) * 0.5F * limbSwingAmount;
            this.rightLeg.xRot = Mth.cos(limbSwing * 0.45F + Mth.PI) * 0.5F * limbSwingAmount;
            this.leftArm.xRot = Mth.cos(limbSwing * 0.45F + Mth.PI) * 0.25F * limbSwingAmount - 0.05F;
            this.rightArm.xRot = Mth.cos(limbSwing * 0.45F) * 0.25F * limbSwingAmount - 0.05F;
            this.leftArm.xRot += Mth.sin(ageInTicks * 0.2F) * 0.03F;
            this.rightArm.xRot += Mth.cos(ageInTicks * 0.18F) * 0.03F;
        }
    }
}
