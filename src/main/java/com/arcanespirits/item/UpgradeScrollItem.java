package com.arcanespirits.item;

import com.arcanespirits.magic.Ritual;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Starts the ritual: RMB on the altar, or RMB in the air near it. */
public class UpgradeScrollItem extends Item {
    public UpgradeScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            BlockPos altar = Ritual.findAltar(level, player.blockPosition());
            if (altar == null) {
                player.displayClientMessage(Component.translatable("message.arcanespirits.ritual.no_altar")
                        .withStyle(ChatFormatting.RED), true);
                serverPlayer.playNotifySound(SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5F, 1.2F);
                return InteractionResultHolder.fail(stack);
            }
            if (!Ritual.perform(server, altar, serverPlayer, stack)) return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.arcanespirits.upgrade_scroll.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.arcanespirits.upgrade_scroll.2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
