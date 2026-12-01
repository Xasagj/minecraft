package com.arcanespirits.item;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.magic.Element;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Mystic armor sits between iron and diamond, amethyst armor matches diamond with a little more toughness.
 * Textures: textures/models/armor/{element}_{tier}_wizard.png (hat, robe, shoes) and _layer_2.png (trousers).
 */
public enum MagicArmorMaterial implements ArmorMaterial {
    FIRE_MYSTIC(Element.FIRE, ArmorTier.MYSTIC),
    FROST_MYSTIC(Element.FROST, ArmorTier.MYSTIC),
    DARK_MYSTIC(Element.DARK, ArmorTier.MYSTIC),
    FIRE_AMETHYST(Element.FIRE, ArmorTier.AMETHYST),
    FROST_AMETHYST(Element.FROST, ArmorTier.AMETHYST),
    DARK_AMETHYST(Element.DARK, ArmorTier.AMETHYST);

    private final Element element;
    private final ArmorTier tier;

    MagicArmorMaterial(Element element, ArmorTier tier) {
        this.element = element;
        this.tier = tier;
    }

    public Element element() { return element; }
    public ArmorTier tier() { return tier; }
    public String id() { return element.id() + "_" + tier.id(); }

    public String wizardTexture() {
        return ArcaneSpirits.MODID + ":textures/models/armor/" + id() + "_wizard.png";
    }

    public static MagicArmorMaterial of(Element element, ArmorTier tier) {
        for (MagicArmorMaterial material : values()) {
            if (material.element == element && material.tier == tier) return material;
        }
        throw new IllegalArgumentException(element + " " + tier);
    }

    private boolean upgraded() { return tier == ArmorTier.AMETHYST; }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        // Same per-slot base values as vanilla armor.
        int base = switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
        return base * (upgraded() ? 35 : 20);
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> upgraded() ? 3 : 2;
            case CHESTPLATE -> upgraded() ? 8 : 6;
            case LEGGINGS -> upgraded() ? 6 : 5;
            case BOOTS -> upgraded() ? 3 : 2;
        };
    }

    @Override
    public int getEnchantmentValue() { return upgraded() ? 22 : 18; }

    @Override
    public SoundEvent getEquipSound() {
        return upgraded() ? SoundEvents.ARMOR_EQUIP_DIAMOND : SoundEvents.ARMOR_EQUIP_IRON;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(upgraded() ? ModRegistry.amethystIngot(element) : ModRegistry.elementIngot(element));
    }

    @Override
    public String getName() { return ArcaneSpirits.MODID + ":" + id(); }

    @Override
    public float getToughness() { return upgraded() ? 2.5F : 1.0F; }

    @Override
    public float getKnockbackResistance() { return upgraded() ? 0.05F : 0.0F; }
}
