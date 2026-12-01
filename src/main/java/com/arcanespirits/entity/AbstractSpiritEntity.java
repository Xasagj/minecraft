package com.arcanespirits.entity;

import com.arcanespirits.magic.Element;
import com.arcanespirits.world.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

public abstract class AbstractSpiritEntity extends Monster {
    protected AbstractSpiritEntity(EntityType<? extends AbstractSpiritEntity> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        xpReward = 5 + random.nextInt(6);
    }

    public abstract Element element();

    /** In the magic world spirits are peaceful: they never pick a fight, but still defend themselves. */
    public boolean isCalm() {
        return ModDimensions.isMagicWorld(level());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        setNoGravity(true);
        if (level().isClientSide && random.nextInt(3) == 0) {
            level().addParticle(element().particle(), getRandomX(0.8), getRandomY(), getRandomZ(0.8), 0, 0.01, 0);
        }
    }

    /** Calm spirits do not keep players awake. */
    @Override
    public boolean isPreventingPlayerRest(Player player) {
        return !isCalm() && super.isPreventingPlayerRest(player);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ALLAY_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ALLAY_DEATH; }

    @Override
    public int getMaxSpawnClusterSize() { return 2; }

    protected static boolean isAirSpawn(LevelAccessor level, BlockPos pos) {
        return level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir();
    }

    protected static boolean notPeaceful(ServerLevelAccessor level) {
        return level.getDifficulty() != Difficulty.PEACEFUL;
    }

    protected static boolean inMagicWorld(ServerLevelAccessor level) {
        return level.getLevel().dimension() == ModDimensions.MAGIC_WORLD;
    }

    /** Over the magic island, not over the void around it. */
    protected static boolean groundBelow(LevelAccessor level, BlockPos pos, int depth) {
        for (int i = 1; i <= depth; i++) {
            if (!level.getBlockState(pos.below(i)).isAir()) return true;
        }
        return false;
    }
}
