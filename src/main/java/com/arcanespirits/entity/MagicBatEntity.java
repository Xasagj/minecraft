package com.arcanespirits.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Friendly glowing bat. Tamed with sweet berries; a tamed bat makes hostile mobs near its owner glow. */
public class MagicBatEntity extends FlyingPetEntity {
    public MagicBatEntity(EntityType<? extends MagicBatEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.FLYING_SPEED, 0.7)
                .add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    @Override
    protected boolean isTreat(ItemStack stack) { return stack.is(Items.SWEET_BERRIES); }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isTame() || tickCount % 200 != 0) return;
        LivingEntity owner = getOwner();
        if (owner == null || owner.distanceToSqr(this) > 256) return;
        // Echolocation: reveals hostile mobs around the owner.
        for (LivingEntity mob : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(16.0),
                e -> e instanceof Enemy && e.isAlive())) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0), this);
        }
        playSound(SoundEvents.BAT_AMBIENT, 0.6F, 1.6F);
    }

    @Override
    protected SoundEvent getAmbientSound() { return random.nextInt(4) == 0 ? SoundEvents.BAT_AMBIENT : null; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.BAT_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.BAT_DEATH; }
}
