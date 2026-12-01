package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.SilverDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Draws the dragon model twice its modelled size, tilted with its flight pitch. */
public class SilverDragonRenderer extends MobRenderer<SilverDragonEntity, SilverDragonModel> {
    private static final ResourceLocation TEXTURE = ArcaneSpirits.id("textures/entity/silver_dragon.png");

    public SilverDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new SilverDragonModel(context.bakeLayer(SilverDragonModel.LAYER)), 2.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(SilverDragonEntity entity) { return TEXTURE; }

    @Override
    protected void scale(SilverDragonEntity entity, PoseStack pose, float partialTick) {
        pose.scale(2.0F, 2.0F, 2.0F);
        pose.mulPose(Axis.XP.rotationDegrees(-entity.getViewXRot(partialTick) * 0.5F));
    }

    /** Its silver scales shine even in the dark. */
    @Override
    protected int getBlockLightLevel(SilverDragonEntity entity, BlockPos pos) {
        return Math.max(8, super.getBlockLightLevel(entity, pos));
    }

    /** No sideways fall when dying: it rises and fades instead. */
    @Override
    protected float getFlipDegrees(SilverDragonEntity entity) { return 0.0F; }
}
