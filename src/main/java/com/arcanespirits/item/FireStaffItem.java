package com.arcanespirits.item;

import com.arcanespirits.magic.FireBeam;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Dropped by the demon. Hold RMB to keep a fire beam going: 9 damage per hit (more than any spell),
 * no mana, no durability, cannot burn.
 */
public class FireStaffItem extends Item {
    public static final float DAMAGE = 9.0F;
    public static final double RANGE = 28.0;
    /** A hit every 4 ticks; creatures still take damage at most twice a second (invulnerability after a hit). */
    private static final int HIT_INTERVAL = 4;

    public FireStaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) { return 72000; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server)) return;
        int used = getUseDuration(stack) - remaining;
        Vec3 eye = user.getEyePosition();
        Vec3 look = user.getLookAngle();
        Vec3 start = eye.add(look.scale(0.6)).add(0.0, -0.15, 0.0);
        FireBeam.fire(server, user, start, look, RANGE, DAMAGE, used % HIT_INTERVAL == 0);
        if (used % 10 == 0) {
            server.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.5F, 0.7F);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.arcanespirits.fire_staff.1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.arcanespirits.fire_staff.2", (int) DAMAGE).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.arcanespirits.fire_staff.3").withStyle(ChatFormatting.DARK_GRAY));
    }
}
