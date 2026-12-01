package com.arcanespirits.entity;

import com.arcanespirits.ModConfigs;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Silver Dragon, summoned at the dragon altar. Flies around its altar and attacks in turns:
 * a diving swoop, a cone of freezing silver breath, lightning strikes (a second of warning first) and a wing gust
 * that blows everyone away. At half health it calls frost spirits and attacks more often.
 * When it dies it rises in light and fades; its reward appears on the altar: the silver egg, the dragon cloak,
 * the dragon eye and plenty of experience.
 */
public class SilverDragonEntity extends FlyingMob implements Enemy {
    public static final int DEATH_TICKS = 80;
    private static final TargetingConditions TARGETS = TargetingConditions.forCombat().range(64.0);

    private enum Phase { CIRCLE, SWOOP, CLIMB, BREATH, LIGHTNING, GUST }

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(Component.translatable("entity.arcanespirits.silver_dragon"),
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_10).setPlayBossMusic(true);

    @Nullable
    private BlockPos home;
    @Nullable
    private LivingEntity target;
    private Phase phase = Phase.CIRCLE;
    private int phaseTicks;
    private double orbitAngle;
    private boolean calledSpirits;
    @Nullable
    private Vec3 strikeAt;

    public SilverDragonEntity(EntityType<? extends SilverDragonEntity> type, Level level) {
        super(type, level);
        xpReward = 0; // given at the altar instead
        noCulling = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 500.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    public void setHome(BlockPos altar) { home = altar.immutable(); }

    @Nullable
    public BlockPos home() { return home; }

    private Vec3 homeCenter() {
        BlockPos h = home != null ? home : blockPosition();
        return Vec3.atCenterOf(h).add(0.0, 12.0, 0.0);
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof LivingEntity attacker && attacker != this && validTarget(attacker)) {
            target = attacker;
        }
        return hurt;
    }

    private boolean validTarget(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity.level() != level()) return false;
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        return entity.position().distanceTo(homeCenter()) < 64.0;
    }

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        if (home == null) home = blockPosition().below(8);
        bossEvent.setProgress(getHealth() / getMaxHealth());

        if (tickCount % 10 == 0 && !validTarget(target)) {
            Player nearest = level.getNearestPlayer(TARGETS, this);
            target = validTarget(nearest) ? nearest : null;
        }
        if (target == null) {
            phase = Phase.CIRCLE;
            if (tickCount % 40 == 0 && getHealth() < getMaxHealth()) heal(2.0F);
            orbit(0.5);
            face(getDeltaMovement());
            return;
        }
        boolean secondPhase = getHealth() < getMaxHealth() / 2;
        if (secondPhase && !calledSpirits) callSpirits(level);

        phaseTicks++;
        switch (phase) {
            case CIRCLE -> {
                orbit(0.8);
                face(getDeltaMovement());
                if (phaseTicks > (secondPhase ? 50 : 90) + random.nextInt(30)) nextAttack();
            }
            case SWOOP -> {
                Vec3 aim = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
                flyTo(aim, 1.6);
                face(getDeltaMovement());
                if (getBoundingBox().inflate(1.5).intersects(target.getBoundingBox())) {
                    float damage = (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * ModConfigs.DAMAGE_MULTIPLIER.get());
                    if (target.hurt(damageSources().mobAttack(this), damage)) {
                        Vec3 push = getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize().scale(1.5);
                        target.push(push.x, 0.6, push.z);
                        target.hurtMarked = true;
                    }
                    setPhase(Phase.CLIMB);
                } else if (phaseTicks > 70) {
                    setPhase(Phase.CLIMB);
                }
            }
            case CLIMB -> {
                flyTo(homeCenter().add(0.0, 4.0, 0.0), 1.0);
                face(getDeltaMovement());
                if (phaseTicks > 40) setPhase(Phase.CIRCLE);
            }
            case BREATH -> tickBreath(level);
            case LIGHTNING -> tickLightning(level);
            case GUST -> tickGust(level);
        }
    }

    private void setPhase(Phase next) {
        phase = next;
        phaseTicks = 0;
        strikeAt = null;
    }

    private void nextAttack() {
        Phase[] attacks = {Phase.SWOOP, Phase.SWOOP, Phase.BREATH, Phase.LIGHTNING, Phase.GUST};
        setPhase(attacks[random.nextInt(attacks.length)]);
        if (phase == Phase.SWOOP) playSound(SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 1.2F);
    }

    // ---- movement ----

    private void orbit(double speed) {
        orbitAngle += 0.03 * speed;
        Vec3 c = homeCenter();
        Vec3 point = c.add(Math.cos(orbitAngle) * 20.0, Math.sin(orbitAngle * 2.0) * 3.0, Math.sin(orbitAngle) * 20.0);
        flyTo(point, speed);
    }

    /** Steers towards a point; FlyingMob friction makes the actual speed settle a bit below the given one. */
    private void flyTo(Vec3 point, double speed) {
        Vec3 delta = point.subtract(position());
        if (delta.lengthSqr() < 0.25) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
            return;
        }
        Vec3 wanted = delta.normalize().scale(speed);
        setDeltaMovement(getDeltaMovement().add(wanted.subtract(getDeltaMovement()).scale(0.2)));
    }

    private void hover(Vec3 point) {
        flyTo(point, 0.5);
    }

    private void face(Vec3 direction) {
        if (direction.horizontalDistanceSqr() < 1.0E-4) return;
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(Mth.rotLerp(0.3F, getYRot(), yaw));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        setXRot((float) Mth.clamp(-Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())), -40.0, 40.0));
    }

    private void faceTarget() {
        if (target != null) face(target.position().subtract(position()));
    }

    private Vec3 mouth() {
        return position().add(0.0, getBbHeight() * 0.6, 0.0).add(Vec3.directionFromRotation(getXRot(), getYRot()).scale(4.0));
    }

    // ---- attacks ----

    /** Hovers at a distance and breathes a cone of freezing silver frost: damage and strong slowness. */
    private void tickBreath(ServerLevel level) {
        Vec3 away = position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
        Vec3 spot = target.position().add(away.lengthSqr() < 1.0 ? new Vec3(10, 0, 0) : away.normalize().scale(10.0)).add(0.0, 6.0, 0.0);
        hover(spot);
        faceTarget();
        if (phaseTicks == 1) playSound(SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.9F);
        if (phaseTicks > 20) {
            Vec3 mouth = mouth();
            Vec3 dir = target.getEyePosition().subtract(mouth).normalize();
            for (int i = 0; i < 6; i++) {
                double spread = 0.25;
                Vec3 v = dir.add((random.nextDouble() - 0.5) * spread, (random.nextDouble() - 0.5) * spread,
                        (random.nextDouble() - 0.5) * spread).scale(0.9);
                level.sendParticles(i % 2 == 0 ? ParticleTypes.SNOWFLAKE : ParticleTypes.END_ROD, mouth.x, mouth.y, mouth.z, 0, v.x, v.y, v.z, 1.0);
            }
            if (phaseTicks % 5 == 0) {
                float damage = (float) (6.0 * ModConfigs.DAMAGE_MULTIPLIER.get());
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(16.0),
                        e -> e != this && e.isAlive() && !(e instanceof FrostSpiritEntity))) {
                    Vec3 to = victim.position().add(0.0, victim.getBbHeight() * 0.5, 0.0).subtract(mouth);
                    if (to.length() > 16.0 || to.normalize().dot(dir) < 0.9) continue;
                    if (victim.hurt(damageSources().mobAttack(this), damage)) {
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2), this);
                        victim.setTicksFrozen(Math.min(victim.getTicksRequiredToFreeze() + 60, victim.getTicksFrozen() + 40));
                    }
                }
                if (phaseTicks % 20 == 0) playSound(SoundEvents.PLAYER_HURT_FREEZE, 3.0F, 0.6F);
            }
        }
        if (phaseTicks > 70) setPhase(Phase.CIRCLE);
    }

    /** Three strikes; each is marked with a column of light a second before it lands. */
    private void tickLightning(ServerLevel level) {
        hover(homeCenter().add(0.0, 6.0, 0.0));
        faceTarget();
        int step = phaseTicks % 30;
        if (step == 1) {
            strikeAt = target.position();
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 3.0F, 1.5F);
        }
        if (strikeAt != null && step < 20) {
            level.sendParticles(ParticleTypes.END_ROD, strikeAt.x, strikeAt.y + 0.2 + random.nextDouble() * 6.0, strikeAt.z, 2, 0.3, 0.1, 0.3, 0.0);
        }
        if (strikeAt != null && step == 20) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(strikeAt);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
            float damage = (float) (9.0 * ModConfigs.DAMAGE_MULTIPLIER.get());
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(strikeAt, strikeAt).inflate(2.5, 3.0, 2.5),
                    e -> e != this && e.isAlive())) {
                victim.hurt(damageSources().lightningBolt(), damage);
            }
            strikeAt = null;
        }
        if (phaseTicks >= 90) setPhase(Phase.CIRCLE);
    }

    /** One huge beat of the wings that throws everyone nearby away. */
    private void tickGust(ServerLevel level) {
        hover(homeCenter());
        faceTarget();
        if (phaseTicks == 15) {
            playSound(SoundEvents.ENDER_DRAGON_FLAP, 6.0F, 0.5F);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(14.0),
                    e -> e != this && e.isAlive() && !(e instanceof FrostSpiritEntity))) {
                Vec3 away = victim.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
                away = away.normalize().scale(1.3);
                victim.push(away.x, 0.5, away.z);
                victim.hurtMarked = true;
            }
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 120, 6.0, 1.0, 6.0, 0.3);
        }
        if (phaseTicks > 35) setPhase(Phase.CIRCLE);
    }

    private void callSpirits(ServerLevel level) {
        calledSpirits = true;
        playSound(SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 0.7F);
        for (int i = 0; i < 3; i++) {
            FrostSpiritEntity spirit = ModRegistry.FROST_SPIRIT.get().create(level);
            if (spirit == null) continue;
            double a = Math.PI * 2 * i / 3;
            Vec3 c = homeCenter();
            spirit.moveTo(c.x + Math.cos(a) * 6, c.y - 8, c.z + Math.sin(a) * 6, 0, 0);
            spirit.setTarget(target);
            level.addFreshEntity(spirit);
            level.sendParticles(ParticleTypes.SNOWFLAKE, spirit.getX(), spirit.getY(), spirit.getZ(), 20, 0.4, 0.4, 0.4, 0.05);
        }
    }

    // ---- death and reward ----

    @Override
    protected void tickDeath() {
        ++deathTime;
        setDeltaMovement(0.0, 0.06, 0.0);
        if (level().isClientSide) return;
        ServerLevel level = (ServerLevel) level();
        if (deathTime == 1) level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 6.0F, 1.2F);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 8, 2.0, 1.5, 2.0, 0.05);
        if (deathTime % 8 == 0) {
            level.sendParticles(ParticleTypes.EXPLOSION, getRandomX(2.0), getRandomY(), getRandomZ(2.0), 1, 0, 0, 0, 0);
        }
        if (deathTime >= DEATH_TICKS && !isRemoved()) {
            spawnReward(level);
            remove(RemovalReason.KILLED);
        }
    }

    /** The reward appears on the altar: the egg on top of it, the cloak, the eye and the experience around it. */
    public void spawnReward(ServerLevel level) {
        BlockPos altar = home != null ? home : blockPosition();
        BlockPos eggPos = altar.above();
        if (level.getBlockState(eggPos).canBeReplaced()) {
            level.setBlockAndUpdate(eggPos, ModRegistry.SILVER_DRAGON_EGG.get().defaultBlockState());
        } else {
            reward(level, altar, new ItemStack(ModRegistry.SILVER_DRAGON_EGG_ITEM.get()));
        }
        reward(level, altar, new ItemStack(ModRegistry.DRAGON_CLOAK.get()));
        reward(level, altar, new ItemStack(ModRegistry.DRAGON_EYE.get()));
        ExperienceOrb.award(level, Vec3.atCenterOf(altar).add(0.0, 1.0, 0.0), 1500);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(eggPos));
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.sendParticles(ParticleTypes.END_ROD, altar.getX() + 0.5, altar.getY() + 1.5, altar.getZ() + 0.5, 100, 1.0, 1.5, 1.0, 0.1);
    }

    private static void reward(ServerLevel level, BlockPos altar, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, altar.getX() + 0.5, altar.getY() + 1.3, altar.getZ() + 0.5, stack);
        item.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.15, 0.25, (level.random.nextDouble() - 0.5) * 0.15);
        item.setGlowingTag(true);
        item.setUnlimitedLifetime();
        level.addFreshEntity(item);
    }

    // ---- boss bar, sounds, saving ----

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.ENDER_DRAGON_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENDER_DRAGON_HURT; }

    @Override
    protected float getSoundVolume() { return 4.0F; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && !isDeadOrDying() && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(1.5), getRandomY(), getRandomZ(1.5), 0, -0.05, 0);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("Home", NbtUtils.writeBlockPos(home));
        tag.putBoolean("CalledSpirits", calledSpirits);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Home")) home = NbtUtils.readBlockPos(tag.getCompound("Home"));
        calledSpirits = tag.getBoolean("CalledSpirits");
        if (hasCustomName()) bossEvent.setName(getDisplayName());
    }
}
