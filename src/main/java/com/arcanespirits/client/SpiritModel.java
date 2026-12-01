package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.AbstractSpiritEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Allay-shaped model: big head, small body, two arms and two wings. 32x32 texture. */
public class SpiritModel<T extends AbstractSpiritEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcaneSpirits.id("spirit"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightWing;
    private final ModelPart leftWing;

    public SpiritModel(ModelPart baked) {
        super(RenderType::entityTranslucent);
        root = baked.getChild("root");
        head = root.getChild("head");
        body = root.getChild("body");
        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");
        rightWing = body.getChild("right_wing");
        leftWing = body.getChild("left_wing");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(),
                PartPose.offset(0.0F, 23.5F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.5F, -5.0F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.offset(0.0F, -4.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 10).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 4.0F, 2.0F)
                .texOffs(0, 16).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 5.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(0.0F, -4.0F, 0.0F));
        body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(23, 0)
                .addBox(-0.75F, -0.5F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offset(-1.75F, 0.5F, 0.0F));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(23, 6)
                .addBox(-0.25F, -0.5F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offset(1.75F, 0.5F, 0.0F));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(16, 14)
                .addBox(0.0F, 1.0F, 0.0F, 0.0F, 5.0F, 8.0F), PartPose.offset(-0.5F, 0.0F, 0.6F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(16, 14)
                .addBox(0.0F, 1.0F, 0.0F, 0.0F, 5.0F, 8.0F), PartPose.offset(0.5F, 0.0F, 0.6F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        float flight = Math.min(limbSwingAmount, 1.0F);
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        root.y += Mth.cos(ageInTicks * 0.15F) * 0.6F;
        body.xRot = flight * 0.7F;
        float flap = Mth.cos(ageInTicks * 0.9F) * 0.4F;
        rightWing.yRot = -0.7F + flap;
        leftWing.yRot = 0.7F - flap;
        rightWing.xRot = 0.4F;
        leftWing.xRot = 0.4F;
        float sway = Mth.cos(ageInTicks * 0.12F) * 0.08F;
        rightArm.zRot = 0.2F + sway;
        leftArm.zRot = -0.2F - sway;
        if (entity.isAggressive()) {
            rightArm.xRot = -1.2F;
            leftArm.xRot = -1.2F;
        }
    }
}
