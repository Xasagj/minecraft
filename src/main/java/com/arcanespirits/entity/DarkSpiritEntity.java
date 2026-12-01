package com.arcanespirits.entity;

import com.arcanespirits.magic.Element;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Hunts in darkness, flees from light. */
public class DarkSpiritEntity extends AbstractSpiritEntity {
    private static final int LIGHT_LIMIT = 8;

    public DarkSpiritEntity(EntityType<? extends DarkSpiritEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Element element() { return Element.DARK; }

    private int lightAt(BlockPos pos) {
        return level().getMaxLocalRawBrightness(pos);
    }

    private boolean inLight() {
        return lightAt(blockPosition()) >= LIGHT_LIMIT;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new FleeLightGoal());
        goalSelector.addGoal(2, new DarkMeleeGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> !isCalm() && !inLight() && lightAt(target.blockPosition()) < LIGHT_LIMIT));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && getTarget() != null && inLight()) setTarget(null);
    }

    public static boolean canSpawn(EntityType<DarkSpiritEntity> type, ServerLevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        // On the magic island they live in dark forests and caves, and are peaceful there.
        if (inMagicWorld(level)) {
            return isAirSpawn(level, pos) && groundBelow(level, pos, 4) && level.getMaxLocalRawBrightness(pos) <= 7;
        }
        if (!notPeaceful(level) || !isAirSpawn(level, pos)) return false;
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) return true;
        return pos.getY() < 0 && level.getMaxLocalRawBrightness(pos) <= 3;
    }

    private class DarkMeleeGoal extends MeleeAttackGoal {
        DarkMeleeGoal() {
            super(DarkSpiritEntity.this, 1.2, false);
        }

        @Override
        public boolean canUse() { return !inLight() && super.canUse(); }

        @Override
        public boolean canContinueToUse() { return !inLight() && super.canContinueToUse(); }
    }

    private class FleeLightGoal extends Goal {
        private Vec3 destination;

        FleeLightGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!inLight()) return false;
            BlockPos origin = blockPosition();
            int best = lightAt(origin);
            destination = null;
            for (int i = 0; i < 24; i++) {
                BlockPos pos = origin.offset(getRandom().nextInt(17) - 8, getRandom().nextInt(9) - 4,
                        getRandom().nextInt(17) - 8);
                if (!level().getBlockState(pos).isAir()) continue;
                int light = lightAt(pos);
                if (light < best) {
                    best = light;
                    destination = Vec3.atCenterOf(pos);
                }
            }
            // Nowhere darker nearby: still move away in a random direction.
            if (destination == null) {
                destination = position().add(getRandom().nextInt(11) - 5, getRandom().nextInt(5) - 1,
                        getRandom().nextInt(11) - 5);
            }
            return true;
        }

        @Override
        public void start() {
            getNavigation().moveTo(destination.x, destination.y, destination.z, 1.5);
        }

        @Override
        public boolean canContinueToUse() {
            return inLight() && !getNavigation().isDone();
        }
    }
}
