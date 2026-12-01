package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/**
 * Wizard clothes, used for the hat, robe and shoes of the magic armor (the trousers use the normal inner armor model).
 * Pointed hat with a wide brim and a bent tip, robe with a long skirt and wide sleeves, shoes with curled toes.
 * Texture 128x64: hat brim 0,0; cone 0,15 / 36,15 / 0,28 / 20,28; hat band 64,8; robe 32,28; skirt 0,44;
 * sleeves 32,44; shoes 64,0; toes 84,0. tools/gen_textures3.py paints the same layout.
 */
public class WizardArmorModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcaneSpirits.id("wizard_armor"), "main");

    private static WizardArmorModel instance;

    public WizardArmorModel(ModelPart root) {
        super(root);
    }

    /** Baked on first use; the parts are only geometry, so one instance serves every wearer. */
    public static WizardArmorModel get() {
        if (instance == null) instance = new WizardArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(LAYER));
        return instance;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -8.5F, -7.0F, 14.0F, 1.0F, 14.0F)
                .texOffs(64, 8).addBox(-4.5F, -9.5F, -4.5F, 9.0F, 1.0F, 9.0F, new CubeDeformation(0.15F)), PartPose.ZERO);
        PartDefinition cone1 = head.addOrReplaceChild("hat_cone1", CubeListBuilder.create().texOffs(0, 15)
                .addBox(-4.5F, -4.0F, -4.5F, 9.0F, 4.0F, 9.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, -0.08F, 0.0F, 0.0F));
        PartDefinition cone2 = cone1.addOrReplaceChild("hat_cone2", CubeListBuilder.create().texOffs(36, 15)
                .addBox(-3.5F, -3.0F, -3.5F, 7.0F, 3.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.15F, 0.0F, 0.0F));
        PartDefinition cone3 = cone2.addOrReplaceChild("hat_cone3", CubeListBuilder.create().texOffs(0, 28)
                .addBox(-2.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, -0.25F, 0.0F, 0.0F));
        cone3.addOrReplaceChild("hat_tip", CubeListBuilder.create().texOffs(20, 28)
                .addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, -0.45F, 0.0F, 0.0F));
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(32, 28).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(1.0F))
                .texOffs(0, 44).addBox(-5.0F, 11.0F, -3.0F, 10.0F, 9.0F, 6.0F), PartPose.ZERO);

        CubeListBuilder sleeve = CubeListBuilder.create().texOffs(32, 44)
                .addBox(-3.5F, -2.5F, -2.5F, 5.0F, 11.0F, 5.0F, new CubeDeformation(0.2F));
        root.addOrReplaceChild("right_arm", sleeve, PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 44).mirror()
                .addBox(-1.5F, -2.5F, -2.5F, 5.0F, 11.0F, 5.0F, new CubeDeformation(0.2F)), PartPose.offset(5.0F, 2.0F, 0.0F));

        CubeListBuilder shoe = CubeListBuilder.create()
                .texOffs(64, 0).addBox(-2.5F, 9.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.1F))
                .texOffs(84, 0).addBox(-1.5F, 10.0F, -5.0F, 3.0F, 2.0F, 3.0F);
        root.addOrReplaceChild("right_leg", shoe, PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", shoe, PartPose.offset(1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
