package com.arcanespirits.item;

import com.arcanespirits.magic.MagicCapability;
import com.arcanespirits.magic.PlayerMagic;
import com.arcanespirits.network.Network;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Silver Dragon reward: an accessory with three dragon spells. RMB casts the selected spell (costs mana),
 * Shift + RMB switches spells. Carried in the off hand it also speeds up mana regeneration by 25%.
 */
public class DragonEyeItem extends Item {
    public enum DragonSpell {
        /** A dragon fireball that leaves a lingering cloud of harming dragon breath. */
        BREATH(25, 60),
        /** Throws the caster high into the air, then slow falling. */
        WINGS(20, 100),
        /** Damages, weakens and throws back every hostile creature around. */
        ROAR(30, 120);

        public final int manaCost;
        public final int cooldown;

        DragonSpell(int manaCost, int cooldown) {
            this.manaCost = manaCost;
            this.cooldown = cooldown;
        }

        public String id() { return name().toLowerCase(Locale.ROOT); }

        public Component displayName() { return Component.translatable("spell.arcanespirits.dragon_" + id()); }
    }

    private static final String SPELL = "DragonSpell";

    public DragonEyeItem(Properties properties) {
        super(properties);
    }

    public static DragonSpell selected(ItemStack stack) {
        int index = stack.getOrCreateTag().getInt(SPELL);
        DragonSpell[] spells = DragonSpell.values();
        return spells[Math.floorMod(index, spells.length)];
    }

    public static void select(ItemStack stack, DragonSpell spell) {
        stack.getOrCreateTag().putInt(SPELL, spell.ordinal());
    }

    /** Off-hand accessory bonus to mana regeneration. */
    public static double regenMultiplier(Player player) {
        return player.getOffhandItem().getItem() instanceof DragonEyeItem ? 1.25 : 1.0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            DragonSpell next = DragonSpell.values()[(selected(stack).ordinal() + 1) % DragonSpell.values().length];
            select(stack, next);
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.arcanespirits.dragon_eye.selected", next.displayName())
                        .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (player instanceof ServerPlayer serverPlayer && cast(serverPlayer, selected(stack))) {
            player.getCooldowns().addCooldown(this, selected(stack).cooldown);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Casts a dragon spell, paying its mana. Returns false (with a message) without enough mana. */
    public static boolean cast(ServerPlayer player, DragonSpell spell) {
        PlayerMagic magic = MagicCapability.get(player);
        if (magic == null) return false;
        boolean free = player.getAbilities().instabuild;
        if (!free && magic.mana() < spell.manaCost) {
            player.displayClientMessage(Component.translatable("message.arcanespirits.no_mana", spell.manaCost, (int) magic.mana()).withStyle(ChatFormatting.RED), true);
            return false;
        }
        ServerLevel level = player.serverLevel();
        switch (spell) {
            case BREATH -> breath(level, player);
            case WINGS -> wings(level, player);
            case ROAR -> roar(level, player);
        }
        if (!free) {
            magic.setMana(magic.mana() - spell.manaCost);
            Network.sync(player, magic);
        }
        return true;
    }

    private static void breath(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        DragonFireball fireball = new DragonFireball(level, player, look.x, look.y, look.z);
        Vec3 start = player.getEyePosition().add(look.scale(1.5));
        fireball.setPos(start.x, start.y, start.z);
        level.addFreshEntity(fireball);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    private static void wings(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 1.2, 1.25, look.z * 1.2);
        player.hurtMarked = true;
        player.resetFallDistance();
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140, 0, false, false, true));
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 30, 0.8, 0.2, 0.8, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.0F, 1.3F);
    }

    private static void roar(ServerLevel level, ServerPlayer player) {
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0),
                e -> e != player && e.isAlive() && !e.isAlliedTo(player) && e.distanceToSqr(player) < 64.0)) {
            if (victim instanceof Player other && !player.canHarmPlayer(other)) continue;
            if (victim instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID())) continue;
            victim.hurt(player.damageSources().indirectMagic(player, player), 6.0F);
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0), player);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), player);
            Vec3 away = victim.position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize();
            victim.push(away.x * 1.5, 0.4, away.z * 1.5);
            victim.hurtMarked = true;
        }
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            level.sendParticles(ParticleTypes.SONIC_BOOM, player.getX() + Math.cos(a) * 4, player.getY() + 1.0,
                    player.getZ() + Math.sin(a) * 4, 1, 0, 0, 0, 0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.5F, 1.2F);
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        DragonSpell current = selected(stack);
        for (DragonSpell spell : DragonSpell.values()) {
            tooltip.add(Component.literal(spell == current ? "▶ " : "  ").append(spell.displayName())
                    .append(" (" + spell.manaCost + ")")
                    .withStyle(spell == current ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.arcanespirits.dragon_eye.use").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.arcanespirits.dragon_eye.offhand").withStyle(ChatFormatting.DARK_GRAY));
    }
}
