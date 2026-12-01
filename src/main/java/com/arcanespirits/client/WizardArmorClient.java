package com.arcanespirits.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Client side of MagicArmorItem: hat, robe and shoes use the wizard model, trousers keep the normal inner model. */
public final class WizardArmorClient implements IClientItemExtensions {
    public static final WizardArmorClient INSTANCE = new WizardArmorClient();

    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                                                  HumanoidModel<?> original) {
        return slot == EquipmentSlot.LEGS ? original : WizardArmorModel.get();
    }

    private WizardArmorClient() {}
}
