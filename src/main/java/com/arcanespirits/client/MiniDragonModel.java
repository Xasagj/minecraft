package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.MiniDragonEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Four-legged little dragon with neck, horned head, two-part tail and wings. 64x64 texture, layout:
 * body 0,0; neck 32,0; head 32,8; snout 52,0; horn 52,6; tail 0,16 and 18,16; legs 34,18; wings 0,26.
 */
public class MiniDragonModel extends HierarchicalModel<MiniDragonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcaneSpirits.id("mini_dragon"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart tailTip;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public MiniDragonModel(ModelPart baked) {
        root = baked.getChild("root");
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tail_tip");
        rightWing = body.getChild("right_wing");
        leftWing = body.getChild("left_wing");
        rightFrontLeg = root.getChild("right_front_leg");
        leftFrontLeg = root.getChild("left_front_leg");
        rightHindLeg = root.getChild("right_hind_leg");
        leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3.0F, -3.0F, -5.0F, 6.0F, 5.0F, 10.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-1.5F, -1.5F, -4.0F, 3.0F, 3.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -1.5F, -5.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(32, 8)
                .addBox(-2.5F, -2.5F, -5.0F, 5.0F, 4.0F, 5.0F)
                .texOffs(52, 0).addBox(-1.5F, -1.0F, -8.0F, 3.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.5F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_horn", CubeListBuilder.create().texOffs(52, 6)
                .addBox(-0.5F, -3.0F, 0.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, -2.5F, -1.5F, -0.6F, 0.0F, 0.0F));
        head.addOrReplaceChild("left_horn", CubeListBuilder.create().texOffs(52, 6).mirror()
                .addBox(-0.5F, -3.0F, 0.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(1.5F, -2.5F, -1.5F, -0.6F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -1.0F, 5.0F, -0.2F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(18, 16)
                .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.2F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 26)
                .addBox(-8.0F, 0.0F, -3.0F, 8.0F, 0.0F, 7.0F), PartPose.offset(-3.0F, -3.0F, -1.0F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 26).mirror()
                .addBox(0.0F, 0.0F, -3.0F, 8.0F, 0.0F, 7.0F), PartPose.offset(3.0F, -3.0F, -1.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(34, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F);
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.0F, -4.0F, -3.5F));
        root.addOrReplaceChild("left_front_leg", leg, PartPose.offset(2.0F, -4.0F, -3.5F));
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.0F, -4.0F, 3.5F));
        root.addOrReplaceChild("left_hind_leg", leg, PartPose.offset(2.0F, -4.0F, 3.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(MiniDragonEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float headYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        head.yRot = headYaw * Mth.DEG_TO_RAD * 0.6F;
        neck.yRot = headYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;
        tail.yRot = Mth.cos(ageInTicks * 0.12F) * 0.25F;
        tailTip.yRot = Mth.cos(ageInTicks * 0.12F - 1.0F) * 0.35F;

        boolean airborne = !entity.onGround();
        float flap = airborne ? Mth.cos(ageInTicks * 1.1F) * 0.7F : Mth.cos(ageInTicks * 0.08F) * 0.08F;
        rightWing.zRot = (airborne ? 0.1F : 0.9F) + flap;
        leftWing.zRot = -(airborne ? 0.1F : 0.9F) - flap;

        if (entity.isInSittingPose()) {
            body.y += 3.0F;
            for (ModelPart leg : new ModelPart[]{rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                leg.y += 3.0F;
                leg.xRot = -Mth.HALF_PI;
            }
            rightFrontLeg.xRot = -0.3F;
            leftFrontLeg.xRot = -0.3F;
            return;
        }
        float walk = Mth.cos(limbSwing * 0.8F) * 1.2F * limbSwingAmount;
        rightFrontLeg.xRot = walk;
        leftHindLeg.xRot = walk;
        leftFrontLeg.xRot = -walk;
        rightHindLeg.xRot = -walk;
    }
}
