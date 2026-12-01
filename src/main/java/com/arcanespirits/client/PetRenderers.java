package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.MagicBatEntity;
import com.arcanespirits.entity.MiniDragonEntity;
import com.arcanespirits.entity.UnicornEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.AbstractHorseRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Renderers of the magic world creatures (the fairy uses SpiritRenderer). */
public final class PetRenderers {
    public static class Bat extends MobRenderer<MagicBatEntity, MagicBatModel> {
        private static final ResourceLocation TEXTURE = ArcaneSpirits.id("textures/entity/magic_bat.png");

        public Bat(EntityRendererProvider.Context context) {
            super(context, new MagicBatModel(context.bakeLayer(MagicBatModel.LAYER)), 0.25F);
        }

        @Override
        public ResourceLocation getTextureLocation(MagicBatEntity entity) { return TEXTURE; }

        @Override
        protected int getBlockLightLevel(MagicBatEntity entity, BlockPos pos) { return 12; }
    }

    public static class Dragon extends MobRenderer<MiniDragonEntity, MiniDragonModel> {
        public Dragon(EntityRendererProvider.Context context) {
            super(context, new MiniDragonModel(context.bakeLayer(MiniDragonModel.LAYER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(MiniDragonEntity entity) {
            return ArcaneSpirits.id("textures/entity/mini_dragon_" + entity.element().id() + ".png");
        }

        /** The model is drawn at adult size; babies are half as big. */
        @Override
        protected void scale(MiniDragonEntity entity, PoseStack pose, float partialTick) {
            float size = entity.isBaby() ? 0.5F : 1.0F;
            pose.scale(size, size, size);
            shadowRadius = 0.5F * size;
        }
    }

    /** Horse model with a horn on the forehead. The horn gets its colour from an overlay texture. */
    public static class Unicorn extends AbstractHorseRenderer<UnicornEntity, HorseModel<UnicornEntity>> {
        public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcaneSpirits.id("unicorn"), "main");
        private static final ResourceLocation BODY = new ResourceLocation("textures/entity/horse/horse_white.png");
        private static final ResourceLocation HORN = ArcaneSpirits.id("textures/entity/unicorn_horn.png");

        public Unicorn(EntityRendererProvider.Context context) {
            super(context, new HorseModel<>(context.bakeLayer(LAYER)), 1.1F);
            addLayer(new HornLayer(this));
        }

        public static LayerDefinition createLayer() {
            MeshDefinition mesh = HorseModel.createBodyMesh(CubeDeformation.NONE);
            mesh.getRoot().getChild("head_parts").getChild("head").addOrReplaceChild("horn",
                    CubeListBuilder.create().texOffs(60, 0).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -11.0F, -1.0F, 0.45F, 0.0F, 0.0F));
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public ResourceLocation getTextureLocation(UnicornEntity entity) { return BODY; }

        private static class HornLayer extends RenderLayer<UnicornEntity, HorseModel<UnicornEntity>> {
            HornLayer(RenderLayerParent<UnicornEntity, HorseModel<UnicornEntity>> parent) {
                super(parent);
            }

            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, UnicornEntity entity, float limbSwing,
                               float limbSwingAmount, float partialTick, float ageInTicks, float headYaw, float headPitch) {
                if (entity.isInvisible()) return;
                renderColoredCutoutModel(getParentModel(), HORN, pose, buffers, light, entity, 1.0F, 1.0F, 1.0F);
            }
        }
    }

    private PetRenderers() {}
}
