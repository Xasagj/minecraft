package com.arcanespirits.magic;

import com.arcanespirits.ModConfigs;
import com.arcanespirits.block.ArcaneIceBlock;
import com.arcanespirits.entity.SpellBoltEntity;
import com.arcanespirits.entity.SpellZoneEntity;
import com.arcanespirits.network.Network;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** All casting happens on the logical server. */
public final class SpellCasting {
    public static final String TRAIL_IMMUNE_TAG = "ArcaneSpiritsTrailImmune";

    public static boolean cast(ServerPlayer player, Spell spell) {
        PlayerMagic magic = MagicCapability.get(player);
        if (magic == null || player.isSpectator()) return false;

        long now = player.level().getGameTime();
        int lvl = magic.level(spell.element());

        int cooldown = magic.cooldownLeft(spell, now);
        if (cooldown > 0) {
            fail(player, Component.translatable("message.arcanespirits.cooldown", spell.displayName(),
                    String.format("%.1f", cooldown / 20.0F)));
            return false;
        }
        // Elemental armor makes spells of its element cheaper and stronger.
        int cost = (int) Math.ceil(spell.manaCost(lvl) * ArmorBonus.costMultiplier(player, spell.element()) - 1.0E-6);
        float power = ArmorBonus.damageMultiplier(player, spell.element());
        boolean creative = player.getAbilities().instabuild;
        if (!creative && magic.mana() < cost) {
            fail(player, Component.translatable("message.arcanespirits.no_mana", cost, (int) magic.mana()));
            return false;
        }

        boolean success = switch (spell.type()) {
            case ATTACK -> castBolt(player, spell.element(), lvl, power);
            case SHIELD -> castShield(player, magic, spell.element(), lvl);
            case TELEPORT -> castTeleport(player, spell.element(), lvl, power);
            case NOVA -> castNova(player, spell.element(), lvl, power);
            case STORM -> castStorm(player, spell.element(), lvl, power);
        };
        if (!success) {
            fail(player, Component.translatable("message.arcanespirits.no_space"));
            return false;
        }

        if (!creative) magic.setMana(magic.mana() - cost);
        magic.setCooldown(spell, now + spell.cooldownTicks(lvl));
        magic.setActive(spell.element());
        playCastEffects(player, spell);
        ModAdvancements.grant(player, "first_cast");
        Network.sync(player, magic);
        return true;
    }

    private static void fail(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.RED), true);
        player.playNotifySound(SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5F, 1.2F);
    }

    private static void playCastEffects(ServerPlayer player, Spell spell) {
        ServerLevel level = player.serverLevel();
        Element element = spell.element();
        SoundEvent vanilla = switch (element) {
            case FIRE -> SoundEvents.BLAZE_SHOOT;
            case FROST -> SoundEvents.GLASS_BREAK;
            case DARK -> SoundEvents.WITHER_SHOOT;
        };
        level.playSound(null, player.getX(), player.getY(), player.getZ(), vanilla, SoundSource.PLAYERS, 0.4F, 1.3F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModRegistry.castSound(element),
                SoundSource.PLAYERS, 0.9F, 0.95F + level.random.nextFloat() * 0.1F);
        level.sendParticles(element.particle(), player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.4, 0.6, 0.4, 0.03);
    }

    private static boolean castBolt(ServerPlayer player, Element element, int lvl, float power) {
        SpellBoltEntity bolt = new SpellBoltEntity(player.level(), player, element, lvl, power);
        bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.8F, 0.3F);
        return player.level().addFreshEntity(bolt);
    }

    private static boolean castShield(ServerPlayer player, PlayerMagic magic, Element element, int lvl) {
        removeShield(player, magic);
        boolean empowered = ModConfigs.EMPOWERED_SPELLS.get();
        double amount = (6.0 + (lvl - 1) * 2.0 / 3.0) * ModConfigs.SHIELD_MULTIPLIER.get();
        if (empowered && lvl >= 10) amount += 4.0;
        int duration = empowered && lvl >= 5 ? 400 : 300;

        float baseline = player.getAbsorptionAmount();
        player.setAbsorptionAmount(baseline + (float) amount);
        magic.startShield(element, player.level().getGameTime() + duration, (float) amount, baseline, lvl);
        return true;
    }

    /** Removes what is left of the shield without touching absorption from other sources. */
    public static void removeShield(ServerPlayer player, PlayerMagic magic) {
        if (magic.shield() == null) return;
        float current = player.getAbsorptionAmount();
        float left = Math.max(0, Math.min(magic.shieldAmount(), current - magic.shieldBaseline()));
        player.setAbsorptionAmount(Math.max(0, current - left));
        magic.clearShield();
    }

    private static boolean castTeleport(ServerPlayer player, Element element, int lvl, float power) {
        double range = switch (element) {
            case FIRE -> 8.0;
            case FROST -> 10.0;
            case DARK -> 12.0;
        };
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position();
        List<Vec3> path = new ArrayList<>();
        Vec3 destination = null;
        LivingEntity target = null;

        if (element == Element.DARK) {
            target = findTarget(player, range);
            if (target != null) destination = spotBehind(player, target);
        }
        if (destination == null) {
            target = null;
            destination = walkPath(player, range, path);
        }
        if (destination == null || destination.distanceTo(start) < 1.0) return false;

        level.sendParticles(ParticleTypes.POOF, start.x, start.y + 1, start.z, 12, 0.3, 0.5, 0.3, 0.02);
        player.stopRiding();
        player.teleportTo(destination.x, destination.y, destination.z);
        player.resetFallDistance();
        if (target != null) {
            player.lookAt(EntityAnchorArgument.Anchor.EYES, target, EntityAnchorArgument.Anchor.EYES);
        }

        switch (element) {
            case FIRE -> leaveFireTrail(player, start, path);
            case FROST -> {
                freezeUnderFeet(level, start);
                freezeUnderFeet(level, destination);
            }
            case DARK -> player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false, true));
        }
        if (lvl >= 5 && ModConfigs.EMPOWERED_SPELLS.get()) arrivalBurst(player, element, lvl, power);
        particleLine(level, start, destination, element.particle());
        return true;
    }

    /** Moves forward in small steps and stops at the first obstacle, so walls can not be passed. */
    @Nullable
    private static Vec3 walkPath(ServerPlayer player, double range, List<Vec3> path) {
        Vec3 look = player.getLookAngle();
        Vec3 start = player.position();
        Vec3 best = null;
        double lift = 0;
        for (double d = 0.5; d <= range + 1.0E-6; d += 0.5) {
            Vec3 next = start.add(look.x * d, look.y * d + lift, look.z * d);
            if (!isFree(player, next)) {
                // Allow stepping up one block (also covers looking slightly into the ground).
                Vec3 raised = next.add(0, 1.0, 0);
                if (!isFree(player, raised)) break;
                lift += 1.0;
                next = raised;
            }
            best = next;
            path.add(next);
        }
        return best;
    }

    private static boolean isFree(ServerPlayer player, Vec3 pos) {
        AABB box = player.getBoundingBox().move(pos.subtract(player.position()));
        BlockPos blockPos = BlockPos.containing(pos);
        return player.level().isInWorldBounds(blockPos)
                && player.level().getWorldBorder().isWithinBounds(blockPos)
                && player.level().noCollision(player, box);
    }

    @Nullable
    private static LivingEntity findTarget(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        HitResult wall = player.level().clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        AABB search = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.5);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, search,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(), 0.5F);
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    @Nullable
    private static Vec3 spotBehind(ServerPlayer player, LivingEntity target) {
        Vec3 facing = Vec3.directionFromRotation(0, target.getYRot());
        double distance = target.getBbWidth() / 2 + 1.0;
        Vec3 spot = target.position().subtract(facing.scale(distance));
        if (isFree(player, spot)) return spot;
        Vec3 raised = spot.add(0, 1, 0);
        return isFree(player, raised) ? raised : null;
    }

    private static void leaveFireTrail(ServerPlayer player, Vec3 start, List<Vec3> path) {
        ServerLevel level = player.serverLevel();
        player.getPersistentData().putLong(TRAIL_IMMUNE_TAG, level.getGameTime() + 100);
        Set<BlockPos> positions = new LinkedHashSet<>();
        positions.add(BlockPos.containing(start));
        for (int i = 0; i < path.size() - 1; i++) positions.add(BlockPos.containing(path.get(i)));
        BlockState trail = ModRegistry.FIRE_TRAIL.get().defaultBlockState();
        for (BlockPos pos : positions) {
            // Drop the flame down to the ground if the path is slightly above it.
            for (int down = 0; down < 3; down++) {
                BlockPos p = pos.below(down);
                if (level.isEmptyBlock(p) && trail.canSurvive(level, p)) {
                    level.setBlockAndUpdate(p, trail);
                    level.scheduleTick(p, trail.getBlock(), 60 + level.random.nextInt(20));
                    break;
                }
            }
        }
    }

    /** Only replaces air and water sources, so no player build can ever be lost. */
    private static void freezeUnderFeet(ServerLevel level, Vec3 feet) {
        BlockPos center = BlockPos.containing(feet.x, feet.y - 0.2, feet.z);
        for (BlockPos mutable : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            BlockPos pos = mutable.immutable();
            BlockState state = level.getBlockState(pos);
            boolean water = state.is(Blocks.WATER) && state.getFluidState().isSource();
            if (!water && !state.isAir()) continue;
            BlockState ice = ModRegistry.ARCANE_ICE.get().defaultBlockState().setValue(ArcaneIceBlock.WATER, water);
            level.setBlockAndUpdate(pos, ice);
            level.scheduleTick(pos, ice.getBlock(), 60);
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, feet.x, feet.y + 0.1, feet.z, 25, 1.0, 0.1, 1.0, 0.01);
    }

    private static void arrivalBurst(ServerPlayer player, Element element, int lvl, float power) {
        float damage = (float) ((2.0 + lvl * 0.3) * ModConfigs.DAMAGE_MULTIPLIER.get()) * power;
        for (LivingEntity victim : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(2.5), e -> e != player && e.isAlive() && !e.isAlliedTo(player))) {
            if (victim instanceof Player other && !player.canHarmPlayer(other)) continue;
            if (!victim.hurt(player.damageSources().indirectMagic(player, player), damage)) continue;
            switch (element) {
                case FIRE -> victim.setSecondsOnFire(3);
                case FROST -> victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), player);
                case DARK -> victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0), player);
            }
        }
    }

    /**
     * Hits everything around the caster. Fire: burns and pushes away. Frost: strong slowness and freezing.
     * Dark: heals the caster for part of the damage dealt.
     */
    private static boolean castNova(ServerPlayer player, Element element, int lvl, float power) {
        boolean empowered = ModConfigs.EMPOWERED_SPELLS.get();
        final double radius = empowered && lvl >= 5 ? 6.0 : 5.0;
        double base = switch (element) {
            case FIRE -> 6.0;
            case FROST -> 4.0;
            case DARK -> 4.0;
        };
        float damage = (float) (base * (1.0 + 0.08 * (lvl - 1)) * ModConfigs.DAMAGE_MULTIPLIER.get()) * power;
        ServerLevel level = player.serverLevel();
        float drained = 0;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius, 2.0, radius),
                e -> e != player && e.isAlive() && !e.isAlliedTo(player) && e.distanceToSqr(player) <= radius * radius)) {
            if (victim instanceof Player other && !player.canHarmPlayer(other)) continue;
            if (!victim.hurt(player.damageSources().indirectMagic(player, player), damage)) continue;
            switch (element) {
                case FIRE -> {
                    victim.setSecondsOnFire(5);
                    Vec3 away = victim.position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize().scale(0.6);
                    victim.push(away.x, 0.25, away.z);
                    victim.hurtMarked = true;
                }
                case FROST -> {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), player);
                    victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 300));
                }
                case DARK -> drained += damage;
            }
        }
        if (drained > 0) player.heal(Math.min(8.0F, drained * 0.3F));

        for (double r = 1.5; r <= radius + 1.0E-6; r += (radius - 1.5) / 2) {
            int points = (int) (r * 10);
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2 * i / points;
                level.sendParticles(element.particle(), player.getX() + Math.cos(angle) * r, player.getY() + 0.3,
                        player.getZ() + Math.sin(angle) * r, 1, 0.0, 0.1, 0.0, 0.01);
            }
        }
        SoundEvent sound = switch (element) {
            case FIRE -> SoundEvents.FIRECHARGE_USE;
            case FROST -> SoundEvents.PLAYER_HURT_FREEZE;
            case DARK -> SoundEvents.WARDEN_SONIC_CHARGE;
        };
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }

    /** Leaves a lasting zone where the caster looks (a block, a creature, or the ground below the aimed point). */
    private static boolean castStorm(ServerPlayer player, Element element, int lvl, float power) {
        double range = 24.0;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        BlockHitResult wall = player.level().clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 point;
        if (wall.getType() == HitResult.Type.MISS) {
            BlockHitResult ground = player.level().clip(new ClipContext(end, end.add(0.0, -8.0, 0.0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            point = ground.getType() == HitResult.Type.MISS ? end : ground.getLocation();
        } else {
            point = wall.getLocation();
        }
        LivingEntity target = findTarget(player, range);
        if (target != null && target.distanceToSqr(eye) < point.distanceToSqr(eye)) point = target.position();

        boolean empowered = ModConfigs.EMPOWERED_SPELLS.get();
        float radius = empowered && lvl >= 5 ? 5.0F : 4.0F;
        int duration = empowered && lvl >= 10 ? 140 : 100;
        SpellZoneEntity zone = new SpellZoneEntity(player.level(), player, element, lvl, power, radius, duration);
        zone.setPos(point.x, point.y, point.z);
        return player.level().addFreshEntity(zone);
    }

    private static void particleLine(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle) {
        Vec3 delta = to.subtract(from);
        int steps = Math.max(1, (int) (delta.length() * 3));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.add(delta.scale((double) i / steps));
            level.sendParticles(particle, p.x, p.y + 0.9, p.z, 2, 0.15, 0.3, 0.15, 0.01);
        }
    }

    private SpellCasting() {}
}
