package com.arcanespirits.item;

import com.arcanespirits.ModConfigs;
import com.arcanespirits.magic.Element;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Wizard clothes: hat, robe, trousers and shoes. Bonuses are applied in ArmorBonus and GameEvents.
 * Hat, robe and shoes are drawn with the wizard model (client only), the trousers with the normal inner armor model.
 */
public class MagicArmorItem extends ArmorItem {
    private final Element element;
    private final ArmorTier tier;

    public MagicArmorItem(MagicArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
        this.element = material.element();
        this.tier = material.tier();
    }

    public Element element() { return element; }
    public ArmorTier tier() { return tier; }

    /** Forge hook: frost boots walk on powder snow like leather boots. */
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return element == Element.FROST && getType() == Type.BOOTS;
    }

    /** Hat, robe and shoes share one texture made for the wizard model; trousers use {material}_layer_2. */
    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        if (slot == EquipmentSlot.LEGS) return null;
        return ((MagicArmorMaterial) getMaterial()).wizardTexture();
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(com.arcanespirits.client.WizardArmorClient.INSTANCE);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        double bonus = tier == ArmorTier.AMETHYST ? ModConfigs.UPGRADED_PIECE_BONUS.get() : ModConfigs.ARMOR_PIECE_BONUS.get();
        int percent = (int) Math.round(bonus * 100);
        tooltip.add(Component.translatable("tooltip.arcanespirits.armor.piece", element.displayName(), percent, percent)
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.arcanespirits.armor.set_" + element.id())
                .withStyle(ChatFormatting.DARK_GRAY));
        if (tier == ArmorTier.AMETHYST) {
            tooltip.add(Component.translatable("tooltip.arcanespirits.armor.upgraded_set")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
