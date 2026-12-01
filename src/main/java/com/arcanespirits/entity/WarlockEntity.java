package com.arcanespirits.entity;

import com.arcanespirits.magic.Element;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Dark mage: tougher, and sometimes opens a small void rift under its target instead of shooting. */
public class WarlockEntity extends MysticMageEntity {
    public WarlockEntity(EntityType<? extends WarlockEntity> type, Level level) {
        super(type, level);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected Element chooseElement(RandomSource random) { return Element.DARK; }

    @Override
    protected int maxArmorPieces() { return 3; }

    @Override
    public int essenceDrops(RandomSource random) { return 2 + random.nextInt(2); }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (getRandom().nextFloat() < 0.3F) {
            SpellZoneEntity rift = new SpellZoneEntity(level(), this, Element.DARK, 1, 0.6F, 2.5F, 60);
            rift.setPos(target.getX(), target.getY(), target.getZ());
            level().addFreshEntity(rift);
            playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.0F, 0.8F);
        } else {
            shootBolt(target, 1.0F);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.ILLUSIONER_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ILLUSIONER_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ILLUSIONER_DEATH; }
}
