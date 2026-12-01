package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.MagicBatEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Small bat: head with ears, body and two flapping wings. 32x32 texture. */
public class MagicBatModel extends HierarchicalModel<MagicBatEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcaneSpirits.id("magic_bat"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightWing;
    private final ModelPart leftWing;

    public MagicBatModel(ModelPart baked) {
        root = baked.getChild("root");
        body = root.getChild("body");
        head = root.getChild("head");
        rightWing = body.getChild("right_wing");
        leftWing = body.getChild("left_wing");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(16, 0)
                .addBox(-2.0F, -3.0F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.ZERO);
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(0, 8)
                .addBox(-0.5F, -2.0F, 0.0F, 1.0F, 2.0F, 1.0F), PartPose.offset(-1.5F, -3.0F, -0.5F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(0, 8).mirror()
                .addBox(-0.5F, -2.0F, 0.0F, 1.0F, 2.0F, 1.0F), PartPose.offset(1.5F, -3.0F, -0.5F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 12)
                .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.ZERO);
        body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(12, 12)
                .addBox(-7.0F, 0.0F, 0.0F, 7.0F, 6.0F, 0.0F), PartPose.offset(-1.5F, 0.0F, 0.5F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(12, 12).mirror()
                .addBox(0.0F, 0.0F, 0.0F, 7.0F, 6.0F, 0.0F), PartPose.offset(1.5F, 0.0F, 0.5F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(MagicBatEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float headYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        boolean resting = entity.onGround() || entity.isInSittingPose();
        float flap = resting ? 0.0F : Mth.cos(ageInTicks * 1.3F) * Mth.PI * 0.25F;
        rightWing.yRot = resting ? 1.2F : flap;
        leftWing.yRot = resting ? -1.2F : -flap;
        root.y += resting ? 2.0F : Mth.cos(ageInTicks * 0.2F) * 0.8F;
    }
}
