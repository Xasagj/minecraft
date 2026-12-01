package com.arcanespirits.entity;

import com.arcanespirits.magic.Element;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;

/** Never attacks, but anyone touching it takes cold damage. */
public class FrostSpiritEntity extends AbstractSpiritEntity {
    public FrostSpiritEntity(EntityType<? extends FrostSpiritEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Element element() { return Element.FROST; }

    @Override
    public boolean canFreeze() { return false; }

    @Override
    protected boolean shouldDespawnInPeaceful() { return false; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || tickCount % 10 != 0 || !isAlive() || isCalm()) return;
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.15),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator())) {
            if (player.hurt(damageSources().freeze(), 2.0F)) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0), this);
            }
        }
    }

    public static boolean canSpawn(EntityType<FrostSpiritEntity> type, ServerLevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        if (!isAirSpawn(level, pos)) return false;
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) return true;
        // They ignore light, so limit them locally or they would slowly fill the monster cap.
        if (!level.getEntitiesOfClass(FrostSpiritEntity.class, new AABB(pos).inflate(48.0)).isEmpty()
                && random.nextInt(4) != 0) return false;
        if (level.getEntitiesOfClass(FrostSpiritEntity.class, new AABB(pos).inflate(48.0)).size() >= 3) return false;
        // Surface only, and only close to the ground.
        return level.canSeeSky(pos) && (!level.getBlockState(pos.below()).isAir()
                || !level.getBlockState(pos.below(2)).isAir());
    }
}
