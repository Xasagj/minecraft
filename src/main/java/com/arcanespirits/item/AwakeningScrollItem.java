package com.arcanespirits.item;

import com.arcanespirits.world.MysticPortal;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** RMB on a complete mystic brick frame awakens the portal. */
public class AwakeningScrollItem extends Item {
    public AwakeningScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        return MysticPortal.tryActivate(level, context.getClickedPos(), player, context.getItemInHand())
                ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.arcanespirits.awakening_scroll.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.arcanespirits.awakening_scroll.2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
