package com.arcanespirits.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Silver Dragon reward, worn in the chest slot. Gives creative-style flight (double-tap jump) and elytra gliding
 * (jump while falling). Never breaks.
 */
public class DragonCloakItem extends Item implements Equipable {
    /** Marks flight that the cloak granted, so taking it off removes only that. */
    private static final String GRANTED = "ArcaneSpiritsCloakFlight";

    public DragonCloakItem(Properties properties) {
        super(properties);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() { return EquipmentSlot.CHEST; }

    @Override
    public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_ELYTRA; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    /** Forge hook: glide like an elytra. */
    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) { return true; }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        if (!entity.level().isClientSide && (flightTicks + 1) % 10 == 0) entity.gameEvent(GameEvent.ELYTRA_GLIDE);
        return true;
    }

    public static boolean isWearing(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof DragonCloakItem;
    }

    /** Server, every tick: gives creative flight while the cloak is worn and takes it back when it is removed. */
    public static void updateFlight(ServerPlayer player) {
        Abilities abilities = player.getAbilities();
        CompoundTag data = player.getPersistentData();
        if (isWearing(player)) {
            if (!abilities.mayfly) {
                abilities.mayfly = true;
                data.putBoolean(GRANTED, true);
                player.onUpdateAbilities();
            }
        } else if (data.getBoolean(GRANTED)) {
            data.remove(GRANTED);
            if (!player.isCreative() && !player.isSpectator()) {
                abilities.mayfly = false;
                abilities.flying = false;
                player.onUpdateAbilities();
            }
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.arcanespirits.dragon_cloak.1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.arcanespirits.dragon_cloak.2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.arcanespirits.dragon_cloak.3").withStyle(ChatFormatting.DARK_GRAY));
    }
}
