package com.arcanespirits.entity;

import com.arcanespirits.magic.Element;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import java.util.EnumSet;

public class FireSpiritEntity extends AbstractSpiritEntity {
    public FireSpiritEntity(EntityType<? extends FireSpiritEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Element element() { return Element.FIRE; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new ShootFireballGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, target -> !isCalm()));
    }

    @Override
    public boolean isSensitiveToWater() { return true; }

    public static boolean canSpawn(EntityType<FireSpiritEntity> type, ServerLevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        if (inMagicWorld(level)) return isAirSpawn(level, pos) && groundBelow(level, pos, 8);
        return notPeaceful(level) && isAirSpawn(level, pos);
    }

    private static class ShootFireballGoal extends Goal {
        private final FireSpiritEntity spirit;
        private int delay = 20;

        ShootFireballGoal(FireSpiritEntity spirit) {
            this.spirit = spirit;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = spirit.getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public void start() { spirit.setAggressive(true); }

        @Override
        public void stop() { spirit.setAggressive(false); }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            LivingEntity target = spirit.getTarget();
            if (target == null) return;
            spirit.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distance = spirit.distanceToSqr(target);
            boolean visible = spirit.getSensing().hasLineOfSight(target);
            if (distance > 100 || !visible) {
                spirit.getMoveControl().setWantedPosition(target.getX(), target.getY() + 1.5, target.getZ(), 1.0);
            } else {
                spirit.getNavigation().stop();
            }
            if (--delay > 0 || !visible || distance > 256) return;
            delay = 40 + spirit.getRandom().nextInt(20);
            double dx = target.getX() - spirit.getX();
            double dy = target.getY(0.5) - spirit.getY(0.5);
            double dz = target.getZ() - spirit.getZ();
            SmallFireball fireball = new SmallFireball(spirit.level(), spirit, dx, dy, dz);
            fireball.setPos(fireball.getX(), spirit.getY(0.5), fireball.getZ());
            spirit.level().addFreshEntity(fireball);
            spirit.playSound(SoundEvents.BLAZE_SHOOT, 0.7F, 1.4F);
        }
    }
}
