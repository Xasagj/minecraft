package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.SilverDragonEntity;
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
 * The Silver Dragon: long two-part neck, horned head with a jaw, three-part tail, four legs tucked in flight,
 * two-segment wings. Drawn at twice this size by the renderer. 128x128 texture, layout in tools/gen_textures4.py.
 */
public class SilverDragonModel extends HierarchicalModel<SilverDragonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcaneSpirits.id("silver_dragon"), "main");

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart neck2;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart rightWing;
    private final ModelPart rightWingTip;
    private final ModelPart leftWing;
    private final ModelPart leftWingTip;
    private final ModelPart[] legs;

    public SilverDragonModel(ModelPart baked) {
        root = baked.getChild("root");
        ModelPart body = root.getChild("body");
        neck = body.getChild("neck");
        neck2 = neck.getChild("neck2");
        head = neck2.getChild("head");
        jaw = head.getChild("jaw");
        tail = body.getChild("tail");
        tail2 = tail.getChild("tail2");
        tail3 = tail2.getChild("tail3");
        rightWing = body.getChild("right_wing");
        rightWingTip = rightWing.getChild("tip");
        leftWing = body.getChild("left_wing");
        leftWingTip = leftWing.getChild("tip");
        legs = new ModelPart[]{body.getChild("right_front_leg"), body.getChild("left_front_leg"),
                body.getChild("right_hind_leg"), body.getChild("left_hind_leg")};
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-6.0F, -5.0F, -12.0F, 12.0F, 10.0F, 24.0F), PartPose.offset(0.0F, 10.0F, 0.0F));

        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(72, 0)
                .addBox(-3.0F, -3.0F, -8.0F, 6.0F, 6.0F, 8.0F), PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition neck2 = neck.addOrReplaceChild("neck2", CubeListBuilder.create().texOffs(72, 14)
                .addBox(-2.5F, -2.5F, -8.0F, 5.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, -0.15F, 0.0F, 0.0F));
        PartDefinition head = neck2.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-4.0F, -4.0F, -8.0F, 8.0F, 7.0F, 8.0F)
                .texOffs(32, 34).addBox(-3.0F, -2.0F, -14.0F, 6.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.5F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(56, 34)
                .addBox(-2.5F, 0.0F, -6.0F, 5.0F, 2.0F, 6.0F), PartPose.offset(0.0F, 2.0F, -8.0F));
        head.addOrReplaceChild("right_horn", CubeListBuilder.create().texOffs(100, 0)
                .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 8.0F), PartPose.offsetAndRotation(-2.5F, -4.0F, -2.0F, 0.45F, -0.25F, 0.0F));
        head.addOrReplaceChild("left_horn", CubeListBuilder.create().texOffs(100, 0).mirror()
                .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 8.0F), PartPose.offsetAndRotation(2.5F, -4.0F, -2.0F, 0.45F, 0.25F, 0.0F));

        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 49)
                .addBox(-4.0F, -4.0F, 0.0F, 8.0F, 8.0F, 12.0F), PartPose.offsetAndRotation(0.0F, -1.0F, 11.0F, -0.1F, 0.0F, 0.0F));
        PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(40, 49)
                .addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 11.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(0, 69)
                .addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 11.0F));
        tail3.addOrReplaceChild("fin", CubeListBuilder.create().texOffs(32, 69)
                .addBox(-0.5F, -4.0F, 0.0F, 1.0F, 4.0F, 10.0F), PartPose.offset(0.0F, -1.0F, 3.0F));

        for (int side : new int[]{-1, 1}) {
            String name = side < 0 ? "right" : "left";
            float x0 = side < 0 ? -24.0F : 0.0F;
            float x1 = side < 0 ? -20.0F : 0.0F;
            // Bone and membrane of each segment share one builder; the left side is mirrored.
            CubeListBuilder arm = CubeListBuilder.create().texOffs(0, 85);
            CubeListBuilder tipBone = CubeListBuilder.create().texOffs(54, 85);
            if (side > 0) {
                arm.mirror();
                tipBone.mirror();
            }
            PartDefinition wing = body.addOrReplaceChild(name + "_wing",
                    arm.addBox(x0, -1.5F, -1.5F, 24.0F, 3.0F, 3.0F).texOffs(0, 91).addBox(x0, 0.0F, 0.0F, 24.0F, 0.0F, 20.0F),
                    PartPose.offset(side * 5.0F, -4.0F, -6.0F));
            wing.addOrReplaceChild("tip", tipBone.addBox(x1, -1.0F, -1.0F, 20.0F, 2.0F, 2.0F)
                            .texOffs(0, 111).addBox(x1, 0.0F, 0.0F, 20.0F, 0.0F, 16.0F),
                    PartPose.offset(side * 24.0F, 0.0F, 0.0F));
        }

        CubeListBuilder frontLeg = CubeListBuilder.create().texOffs(76, 49).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F);
        CubeListBuilder hindLeg = CubeListBuilder.create().texOffs(92, 49).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 10.0F, 6.0F);
        body.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-5.0F, 3.0F, -8.0F));
        body.addOrReplaceChild("left_front_leg", frontLeg, PartPose.offset(5.0F, 3.0F, -8.0F));
        body.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-5.0F, 3.0F, 8.0F));
        body.addOrReplaceChild("left_hind_leg", hindLeg, PartPose.offset(5.0F, 3.0F, 8.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(SilverDragonEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float headYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        float flap = Mth.cos(ageInTicks * 0.22F);
        rightWing.zRot = flap * 0.55F + 0.1F;
        leftWing.zRot = -flap * 0.55F - 0.1F;
        rightWingTip.zRot = Mth.cos(ageInTicks * 0.22F - 0.8F) * 0.35F;
        leftWingTip.zRot = -Mth.cos(ageInTicks * 0.22F - 0.8F) * 0.35F;
        neck.yRot = Mth.sin(ageInTicks * 0.05F) * 0.12F;
        neck2.yRot = Mth.sin(ageInTicks * 0.05F - 0.5F) * 0.12F;
        jaw.xRot = 0.15F + Math.max(0.0F, Mth.sin(ageInTicks * 0.1F)) * 0.25F;
        tail.yRot = Mth.sin(ageInTicks * 0.08F) * 0.2F;
        tail2.yRot = Mth.sin(ageInTicks * 0.08F - 0.7F) * 0.25F;
        tail3.yRot = Mth.sin(ageInTicks * 0.08F - 1.4F) * 0.3F;
        for (ModelPart leg : legs) leg.xRot = 0.9F; // tucked back in flight
        head.xRot += entity.getXRot() * Mth.DEG_TO_RAD * 0.3F;
    }
}
