package com.arcanespirits.item;

import com.arcanespirits.ModConfigs;
import com.arcanespirits.magic.Element;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Bonuses are applied in ArmorBonus and GameEvents; the item only describes them. */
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
