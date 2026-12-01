package com.arcanespirits.client;

import com.arcanespirits.block.RitualAltarBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the ingot and the amethyst slowly spinning above the altar. */
public class AltarRenderer implements BlockEntityRenderer<RitualAltarBlockEntity> {
    private final ItemRenderer items;

    public AltarRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(RitualAltarBlockEntity altar, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        float time = altar.getLevel() == null ? 0 : altar.getLevel().getGameTime() + partialTick;
        boolean both = !altar.ingot().isEmpty() && !altar.catalyst().isEmpty();
        renderItem(altar, altar.ingot(), both ? -0.17 : 0.0, time, pose, buffers, light, 0);
        renderItem(altar, altar.catalyst(), both ? 0.17 : 0.0, time + 40, pose, buffers, light, 1);
    }

    private void renderItem(RitualAltarBlockEntity altar, ItemStack stack, double offset, float time, PoseStack pose,
                            MultiBufferSource buffers, int light, int seed) {
        if (stack.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.5 + offset, 1.05 + Mth.sin(time / 12.0F) * 0.04, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(time * 2.0F));
        pose.scale(0.6F, 0.6F, 0.6F);
        items.renderStatic(stack, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                altar.getLevel(), (int) altar.getBlockPos().asLong() + seed);
        pose.popPose();
    }
}
