package com.arcanespirits.magic;

import com.arcanespirits.ModConfigs;
import com.arcanespirits.item.ArmorTier;
import com.arcanespirits.item.MagicArmorItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Every piece of elemental armor makes spells of its element stronger and cheaper.
 * A full set of one element adds a passive effect, a full amethyst set also strikes back at attackers.
 */
public final class ArmorBonus {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Sum of piece bonuses for the element, e.g. 0.16 for four mystic pieces. */
    public static double bonus(LivingEntity entity, Element element) {
        double total = 0;
        for (EquipmentSlot slot : SLOTS) {
            if (entity.getItemBySlot(slot).getItem() instanceof MagicArmorItem armor && armor.element() == element) {
                total += armor.tier() == ArmorTier.AMETHYST
                        ? ModConfigs.UPGRADED_PIECE_BONUS.get() : ModConfigs.ARMOR_PIECE_BONUS.get();
            }
        }
        return total;
    }

    public static float damageMultiplier(LivingEntity entity, Element element) {
        return (float) (1.0 + bonus(entity, element));
    }

    public static double costMultiplier(LivingEntity entity, Element element) {
        return Math.max(0.0, 1.0 - bonus(entity, element));
    }

    /** The element of a full set (any tiers mixed), or null. */
    @Nullable
    public static Element fullSet(LivingEntity entity) {
        Element element = null;
        for (EquipmentSlot slot : SLOTS) {
            if (!(entity.getItemBySlot(slot).getItem() instanceof MagicArmorItem armor)) return null;
            if (element != null && armor.element() != element) return null;
            element = armor.element();
        }
        return element;
    }

    /** All four pieces are amethyst armor of one element. */
    public static boolean upgradedSet(LivingEntity entity) {
        if (fullSet(entity) == null) return false;
        for (EquipmentSlot slot : SLOTS) {
            if (((MagicArmorItem) entity.getItemBySlot(slot).getItem()).tier() != ArmorTier.AMETHYST) return false;
        }
        return true;
    }

    public static double regenMultiplier(LivingEntity entity) {
        return upgradedSet(entity) ? 1.25 : 1.0;
    }

    private ArmorBonus() {}
}
