package com.arcanespirits.entity;

import com.arcanespirits.registry.ModRegistry;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Keeps its distance and casts spell bolts of its element, the same ones players cast. */
public class MysticMageEntity extends AbstractMysticMob implements RangedAttackMob {
    public MysticMageEntity(EntityType<? extends MysticMageEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0, 40, 60, 14.0F));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    @Override
    protected int maxArmorPieces() { return 2; }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        shootBolt(target, 0.8F);
    }

    protected void shootBolt(LivingEntity target, float power) {
        SpellBoltEntity bolt = new SpellBoltEntity(level(), this, element(), 1, power);
        double dx = target.getX() - getX();
        double dy = target.getY(0.5) - bolt.getY();
        double dz = target.getZ() - getZ();
        bolt.shoot(dx, dy, dz, 1.3F, 4.0F);
        level().addFreshEntity(bolt);
        playSound(ModRegistry.castSound(element()), 1.0F, 0.9F + getRandom().nextFloat() * 0.2F);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.EVOKER_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.EVOKER_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.EVOKER_DEATH; }
}
