package com.arcanespirits.magic;

import com.arcanespirits.ModConfigs;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A straight beam of fire, used by the Staff of the Fire Beam and by the demon.
 * Stops at the first solid block, hits every creature on its way, sets them on fire. Never changes blocks.
 */
public final class FireBeam {
    /** Where the beam ended and how many creatures it hurt. */
    public record Result(Vec3 end, int hits, int candidates) {}

    /** Fires one beam pulse. */
    public static Result fire(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 direction, double range,
                            float damage, boolean hurt) {
        Vec3 dir = direction.normalize();
        Vec3 to = from.add(dir.scale(range));
        BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();

        int hits = 0;
        int candidates = 0;
        if (hurt) {
            final Vec3 end = to;
            float amount = (float) (damage * ModConfigs.DAMAGE_MULTIPLIER.get());
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(1.0),
                    e -> e != shooter && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(shooter))) {
                if (victim instanceof Player target && shooter instanceof Player attacker && !attacker.canHarmPlayer(target)) continue;
                candidates++;
                if (victim.getBoundingBox().inflate(0.3).clip(from, end).isEmpty()) continue;
                if (victim.hurt(shooter.damageSources().indirectMagic(shooter, shooter), amount)) {
                    victim.setSecondsOnFire(5);
                    hits++;
                }
            }
        }

        double length = to.distanceTo(from);
        int steps = Math.max(1, (int) (length * 3));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.add(dir.scale(length * i / steps));
            level.sendParticles(i % 4 == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
        }
        level.sendParticles(ParticleTypes.LAVA, to.x, to.y, to.z, 1, 0.1, 0.1, 0.1, 0.0);
        level.sendParticles(ParticleTypes.SMOKE, to.x, to.y, to.z, 3, 0.15, 0.15, 0.15, 0.02);
        return new Result(to, hits, candidates);
    }

    private FireBeam() {}
}
