package com.arcanespirits.item;

import com.arcanespirits.world.BondSummons;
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
import java.util.UUID;

/**
 * RMB on your tamed creature binds it (handled in GameEvents, before the creature's own interaction).
 * RMB in the air calls the bound creature to you, from any dimension. 5 s cooldown.
 */
public class BondCrystalItem extends Item {
    public static final int COOLDOWN_TICKS = 100;

    public BondCrystalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            UUID id = BondSummons.boundId(stack);
            if (id == null) {
                player.displayClientMessage(Component.translatable("message.arcanespirits.bond.unbound")
                        .withStyle(ChatFormatting.YELLOW), true);
                return InteractionResultHolder.fail(stack);
            }
            BondSummons.summon(serverPlayer, id);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) { return BondSummons.boundId(stack) != null; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String name = BondSummons.boundName(stack);
        if (name == null) {
            tooltip.add(Component.translatable("tooltip.arcanespirits.bond.unbound").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.arcanespirits.bond.bound", name).withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.translatable("tooltip.arcanespirits.bond.use").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
