package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.AbstractMysticMob;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Humanoid renderer with an armor layer, so the broken mystic armor is visible. Ghosts are translucent and glow. */
public class MysticMobRenderer<T extends AbstractMysticMob> extends HumanoidMobRenderer<T, MysticHumanoidModel<T>> {
    private final ResourceLocation texture;
    private final boolean ghost;

    public MysticMobRenderer(EntityRendererProvider.Context context, String name, boolean ghost) {
        super(context, new MysticHumanoidModel<T>(context.bakeLayer(MysticHumanoidModel.LAYER), ghost), 0.5F);
        this.texture = ArcaneSpirits.id("textures/entity/" + name + ".png");
        this.ghost = ghost;
        if (!ghost) {
            addLayer(new HumanoidArmorLayer<>(this,
                    new HumanoidModel<T>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidModel<T>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                    context.getModelManager()));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) { return texture; }

    @Nullable
    @Override
    protected RenderType getRenderType(T entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        if (ghost && bodyVisible) return RenderType.entityTranslucent(getTextureLocation(entity));
        return super.getRenderType(entity, bodyVisible, translucent, glowing);
    }

    @Override
    protected int getBlockLightLevel(T entity, BlockPos pos) {
        return ghost ? Math.max(12, super.getBlockLightLevel(entity, pos)) : super.getBlockLightLevel(entity, pos);
    }
}
