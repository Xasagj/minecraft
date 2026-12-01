package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

public class SpiritRenderer<T extends Mob> extends MobRenderer<T, SpiritModel<T>> {
    private final ResourceLocation texture;

    public SpiritRenderer(EntityRendererProvider.Context context, String name) {
        super(context, new SpiritModel<>(context.bakeLayer(SpiritModel.LAYER)), 0.35F);
        texture = ArcaneSpirits.id("textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) { return texture; }

    /** Spirits glow, like the Allay. */
    @Override
    protected int getBlockLightLevel(T entity, BlockPos pos) { return 15; }
}
