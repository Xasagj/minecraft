package com.arcanespirits.item;

import com.arcanespirits.magic.Spell;
import com.arcanespirits.magic.SpellCasting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ScrollItem extends Item {
    private final Spell spell;

    public ScrollItem(Spell spell, Properties properties) {
        super(properties);
        this.spell = spell;
    }

    public Spell spell() { return spell; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            if (!SpellCasting.cast(serverPlayer, spell)) {
                return InteractionResultHolder.fail(stack);
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(spell.displayName());
        tooltip.add(Component.translatable("tooltip.arcanespirits.element", spell.element().displayName())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.arcanespirits.mana_cost", spell.manaCost(1))
                .withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("tooltip.arcanespirits.scroll_use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
