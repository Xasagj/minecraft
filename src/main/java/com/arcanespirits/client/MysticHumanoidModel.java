package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.AbstractMysticMob;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;

import java.util.function.Function;

/**
 * Player-shaped model (64x64 texture, standard humanoid layout) for the mystic mobs.
 * Archers draw the bow like skeletons, casters raise both arms like illagers, ghosts float with arms forward.
 */
public class MysticHumanoidModel<T extends AbstractMysticMob> extends HumanoidModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcaneSpirits.id("mystic_humanoid"), "main");

    private final boolean ghost;

    public MysticHumanoidModel(ModelPart root, boolean ghost) {
        super(root, renderType(ghost));
        this.ghost = ghost;
    }

    private static Function<ResourceLocation, RenderType> renderType(boolean ghost) {
        return ghost ? RenderType::entityTranslucent : RenderType::entityCutoutNoCull;
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64);
    }

    private static boolean holdsBow(AbstractMysticMob entity) {
        return entity.getMainHandItem().is(Items.BOW);
    }

    @Override
    public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
        rightArmPose = ArmPose.EMPTY;
        leftArmPose = ArmPose.EMPTY;
        if (entity.isAggressive() && holdsBow(entity)) {
            if (entity.getMainArm() == HumanoidArm.RIGHT) rightArmPose = ArmPose.BOW_AND_ARROW;
            else leftArmPose = ArmPose.BOW_AND_ARROW;
        }
        super.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (ghost) {
            AnimationUtils.animateZombieArms(leftArm, rightArm, entity.isAggressive(), attackTime, ageInTicks);
            rightLeg.xRot = 0.2F + Mth.cos(ageInTicks * 0.1F) * 0.05F;
            leftLeg.xRot = 0.2F - Mth.cos(ageInTicks * 0.1F) * 0.05F;
            rightLeg.yRot = 0.0F;
            leftLeg.yRot = 0.0F;
        } else if (entity.isAggressive() && !holdsBow(entity)) {
            rightArm.z = 0.0F;
            rightArm.x = -5.0F;
            leftArm.z = 0.0F;
            leftArm.x = 5.0F;
            rightArm.xRot = Mth.cos(ageInTicks * 0.6662F) * 0.25F;
            leftArm.xRot = Mth.cos(ageInTicks * 0.6662F) * 0.25F;
            rightArm.zRot = 2.3561945F;
            leftArm.zRot = -2.3561945F;
            rightArm.yRot = 0.0F;
            leftArm.yRot = 0.0F;
        }
    }
}
