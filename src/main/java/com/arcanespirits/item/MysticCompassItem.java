package com.arcanespirits.item;

import com.arcanespirits.world.MagicTravel;
import com.arcanespirits.world.ModDimensions;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Hold RMB for 3 seconds: to the magic island, or home from it. 32 uses, 10 s cooldown. */
public class MysticCompassItem extends Item {
    public static final int USE_TICKS = 60;
    public static final int COOLDOWN_TICKS = 200;

    public MysticCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) { return USE_TICKS; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide) {
            double angle = remaining * 0.4;
            level.addParticle(ParticleTypes.REVERSE_PORTAL, entity.getX() + Math.cos(angle), entity.getY() + 0.2
                    + (USE_TICKS - remaining) * 0.03, entity.getZ() + Math.sin(angle), 0, 0.05, 0);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player && MagicTravel.compassTravel(player)) {
            InteractionHand hand = player.getUsedItemHand();
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return stack;
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        boolean inMagic = level != null && ModDimensions.isMagicWorld(level);
        tooltip.add(Component.translatable(inMagic ? "tooltip.arcanespirits.compass.home" : "tooltip.arcanespirits.compass.island")
                .withStyle(ChatFormatting.GRAY));
    }
}
