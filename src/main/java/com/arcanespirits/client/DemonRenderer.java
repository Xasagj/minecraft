package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.DemonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.WardenModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The demon is drawn with the warden model and animations, tinted ember red, with fire-coloured glowing spots,
 * plus its own horns on the head and bat wings on the back.
 */
public class DemonRenderer extends MobRenderer<DemonEntity, WardenModel<DemonEntity>> {
    public static final ModelLayerLocation EXTRAS = new ModelLayerLocation(ArcaneSpirits.id("demon_extras"), "main");
    private static final ResourceLocation WARDEN = new ResourceLocation("textures/entity/warden/warden.png");
    private static final ResourceLocation GLOW = new ResourceLocation("textures/entity/warden/warden_bioluminescent_layer.png");
    private static final ResourceLocation HEART = new ResourceLocation("textures/entity/warden/warden_heart.png");
    private static final ResourceLocation EXTRAS_TEXTURE = ArcaneSpirits.id("textures/entity/demon_extras.png");

    public DemonRenderer(EntityRendererProvider.Context context) {
        super(context, new WardenModel<>(context.bakeLayer(ModelLayers.WARDEN)), 0.9F);
        addLayer(new BodyLayer(this));
        addLayer(new ExtrasLayer(this, context.bakeLayer(EXTRAS)));
    }

    @Override
    public ResourceLocation getTextureLocation(DemonEntity entity) { return WARDEN; }

    /** The body itself is drawn by BodyLayer with a colour tint, so the plain pass is skipped. */
    @Nullable
    @Override
    protected RenderType getRenderType(DemonEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        return glowing ? RenderType.outline(WARDEN) : null;
    }

    /** Horns (3 segments each, curving back) and bat wings. 64x64 texture demon_extras.png. */
    public static LayerDefinition createExtrasLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (int side : new int[]{-1, 1}) {
            String name = side < 0 ? "right" : "left";
            PartDefinition horn = root.addOrReplaceChild(name + "_horn", CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F), PartPose.offsetAndRotation(side * 5.5F, -15.5F, -1.0F, -0.35F, 0.0F, side * 0.45F));
            PartDefinition mid = horn.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(12, 0)
                    .addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -3.5F, 0.0F, -0.5F, 0.0F, side * -0.2F));
            mid.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(20, 0)
                    .addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -3.5F, 0.0F, -0.6F, 0.0F, 0.0F));
            PartDefinition wing = root.addOrReplaceChild(name + "_wing", CubeListBuilder.create().texOffs(0, 8)
                    .addBox(side < 0 ? -14.0F : 0.0F, -1.0F, -1.0F, 14.0F, 2.0F, 2.0F), PartPose.offset(side * 6.0F, -10.0F, 7.0F));
            CubeListBuilder membrane = CubeListBuilder.create().texOffs(0, 12);
            if (side > 0) membrane.mirror();
            wing.addOrReplaceChild("membrane", membrane.addBox(side < 0 ? -14.0F : 0.0F, 0.0F, 0.0F, 14.0F, 16.0F, 0.0F),
                    PartPose.offset(0.0F, 1.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Nullable
    private static ModelPart find(ModelPart root, String... path) {
        ModelPart part = root;
        try {
            for (String name : path) part = part.getChild(name);
            return part;
        } catch (RuntimeException missing) {
            return null;
        }
    }

    /** Draws the warden body tinted ember red, then the glowing spots in fire colours. */
    private static class BodyLayer extends RenderLayer<DemonEntity, WardenModel<DemonEntity>> {
        BodyLayer(RenderLayerParent<DemonEntity, WardenModel<DemonEntity>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, DemonEntity entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float headYaw, float headPitch) {
            if (entity.isInvisible()) return;
            int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(WARDEN)), light, overlay,
                    0.85F, 0.25F, 0.18F, 1.0F);
            float pulse = 0.6F + 0.4F * Mth.sin(ageInTicks * 0.15F);
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(GLOW)), light, overlay,
                    1.0F, 0.45F * pulse + 0.2F, 0.05F, pulse);
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(HEART)), light, overlay,
                    1.0F, 0.7F, 0.2F, 1.0F);
        }
    }

    /** Horns follow the warden head, wings follow its body and flap faster in the air. */
    private static class ExtrasLayer extends RenderLayer<DemonEntity, WardenModel<DemonEntity>> {
        private final ModelPart rightHorn;
        private final ModelPart leftHorn;
        private final ModelPart rightWing;
        private final ModelPart leftWing;

        ExtrasLayer(RenderLayerParent<DemonEntity, WardenModel<DemonEntity>> parent, ModelPart extras) {
            super(parent);
            rightHorn = extras.getChild("right_horn");
            leftHorn = extras.getChild("left_horn");
            rightWing = extras.getChild("right_wing");
            leftWing = extras.getChild("left_wing");
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, DemonEntity entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float headYaw, float headPitch) {
            if (entity.isInvisible()) return;
            ModelPart root = getParentModel().root();
            ModelPart bone = find(root, "bone");
            ModelPart body = find(root, "bone", "body");
            ModelPart head = find(root, "bone", "body", "head");
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(EXTRAS_TEXTURE));
            int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);

            boolean airborne = !entity.onGround();
            float flap = airborne ? Mth.cos(ageInTicks * 0.9F) * 0.6F : Mth.cos(ageInTicks * 0.1F) * 0.08F;
            float spread = airborne ? 0.3F : 1.1F;
            rightWing.yRot = spread + flap;
            leftWing.yRot = -spread - flap;
            rightWing.zRot = airborne ? 0.0F : -0.4F;
            leftWing.zRot = airborne ? 0.0F : 0.4F;

            pose.pushPose();
            root.translateAndRotate(pose);
            if (bone != null) bone.translateAndRotate(pose);
            if (body != null) body.translateAndRotate(pose);
            else pose.translate(0.0F, 3.0F / 16.0F, 0.0F);
            rightWing.render(pose, buffer, light, overlay);
            leftWing.render(pose, buffer, light, overlay);
            if (head != null) head.translateAndRotate(pose);
            else pose.translate(0.0F, -13.0F / 16.0F, 0.0F);
            rightHorn.render(pose, buffer, light, overlay);
            leftHorn.render(pose, buffer, light, overlay);
            pose.popPose();
        }
    }
}
