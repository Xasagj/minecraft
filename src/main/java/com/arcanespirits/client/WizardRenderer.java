package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.WizardEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

/** Bearded old wizard; his hat and robe are the mod's amethyst wizard clothes, drawn by the armor layer. */
public class WizardRenderer extends HumanoidMobRenderer<WizardEntity, HumanoidModel<WizardEntity>> {
    private static final ResourceLocation TEXTURE = ArcaneSpirits.id("textures/entity/wizard.png");

    public WizardRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(MysticHumanoidModel.LAYER)), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<WizardEntity>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<WizardEntity>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(WizardEntity entity) { return TEXTURE; }
}
