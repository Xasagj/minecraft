package com.arcanespirits.entity;

import com.arcanespirits.registry.ModRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A white horse with a horn: tamed, saddled and bred exactly like a horse (golden carrots, golden apples),
 * but always fast and a good jumper. Its rider slowly regenerates health.
 */
public class UnicornEntity extends Horse {
    public UnicornEntity(EntityType<? extends UnicornEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractHorse.createBaseHorseAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3375);
    }

    /** Fixed high stats instead of the random horse ones. */
    @Override
    protected void randomizeAttributes(RandomSource random) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(30.0);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3 + random.nextDouble() * 0.04);
        getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(0.9 + random.nextDouble() * 0.1);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getRandomX(0.6), getY() + getBbHeight() + 0.1,
                        getRandomZ(0.6), 0, 0.02, 0);
            }
        } else if (tickCount % 100 == 0) {
            LivingEntity rider = getControllingPassenger();
            if (rider != null) rider.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false, true), this);
        }
    }

    /** Two unicorns give a unicorn foal, a unicorn and a horse give a horse. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        if (partner instanceof UnicornEntity) {
            UnicornEntity foal = ModRegistry.UNICORN.get().create(level);
            if (foal != null) setOffspringAttributes(partner, foal);
            return foal;
        }
        return super.getBreedOffspring(level, partner);
    }
}
