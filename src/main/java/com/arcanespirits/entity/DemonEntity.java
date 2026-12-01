package com.arcanespirits.entity;

import com.arcanespirits.ModConfigs;
import com.arcanespirits.magic.Element;
import com.arcanespirits.magic.FireBeam;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The fire demon, built on the warden: it keeps the warden's body, animations and sounds, but none of its senses.
 * Instead of the warden brain it fights with its own pattern: leaps with a wing glide and a fiery landing,
 * fireball volleys, a ring of flame when cornered and a long fire beam. Below half health it calls fire spirits.
 * When killed it gathers its fire for 5 seconds and explodes, leaving a 15 block crater and the Staff of the Fire Beam.
 */
public class DemonEntity extends Warden {
    public static final int EMERGE_TICKS = 134;
    public static final int ROAR_TICKS = 60;
    public static final int DEATH_TICKS = 100;
    public static final double CRATER_RADIUS = 7.5;
    private static final int BEAM_CHARGE = 20;
    private static final int BEAM_FIRE = 50;

    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(Component.translatable("entity.arcanespirits.demon"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10).setDarkenScreen(true);

    @Nullable
    private LivingEntity demonTarget;
    private int poseTicks;
    private int castCooldown = 60;
    private int leapCooldown = 100;
    private int beamTicks;
    private Vec3 beamDirection = Vec3.ZERO;
    private boolean leaping;
    private boolean calledSpirits;

    public DemonEntity(EntityType<? extends DemonEntity> type, Level level) {
        super(type, level);
        xpReward = 300;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ---- target: the warden keeps its target in its brain, the demon uses a plain field ----

    @Nullable
    @Override
    public LivingEntity getTarget() { return demonTarget; }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        demonTarget = target;
        super.setTarget(target);
    }

    /** Standing still while rising from the ground and while roaring. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || getPose() == Pose.EMERGING || getPose() == Pose.ROARING;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && demonTarget == null && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
            setTarget(attacker);
        }
        return hurt;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isDeadOrDying()) return;
        // Rising and roaring are timed here: the warden brain that normally ends them does not run.
        if (getPose() == Pose.EMERGING && ++poseTicks >= EMERGE_TICKS) {
            poseTicks = 0;
            setPose(Pose.ROARING);
            playSound(SoundEvents.WARDEN_ROAR, 4.0F, 0.8F);
        } else if (getPose() == Pose.ROARING && ++poseTicks >= ROAR_TICKS) {
            poseTicks = 0;
            setPose(Pose.STANDING);
        }
    }

    /** Replaces the warden brain, its darkness pulses and its anger system. */
    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        bossEvent.setProgress(getHealth() / getMaxHealth());
        if (leaping && onGround() && tickCount % 2 == 0) land(level);

        LivingEntity target = demonTarget;
        if (target == null || !target.isAlive() || (target instanceof Player player && (player.isCreative() || player.isSpectator()))) {
            setTarget(null);
            beamTicks = 0;
            return;
        }
        getLookControl().setLookAt(target, 30.0F, 30.0F);
        boolean secondPhase = getHealth() < getMaxHealth() / 2;
        if (secondPhase && !calledSpirits) callSpirits(level, target);

        if (beamTicks > 0) {
            tickBeam(level, target);
            return;
        }
        double distance = distanceTo(target);
        if (--castCooldown <= 0 && hasLineOfSight(target)) {
            int roll = random.nextInt(10);
            if (distance < 5.0) castFlameRing(level);
            else if (roll < 3) startBeam(target);
            else castFireballs(level, target);
            castCooldown = (secondPhase ? 35 : 55) + random.nextInt(25);
        }
        if (--leapCooldown <= 0 && onGround() && distance > 8.0 && distance < 28.0) leapAt(target);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Wings: every fall becomes a glide.
        Vec3 motion = getDeltaMovement();
        if (!onGround() && motion.y < -0.15) setDeltaMovement(motion.x, motion.y * 0.7, motion.z);
        if (level().isClientSide && random.nextInt(3) == 0 && !isDeadOrDying()) {
            level().addParticle(random.nextBoolean() ? ParticleTypes.FLAME : ParticleTypes.SMOKE,
                    getRandomX(0.8), getRandomY(), getRandomZ(0.8), 0, 0.03, 0);
        }
    }

    private Vec3 mouth() {
        return position().add(0.0, getBbHeight() * 0.75, 0.0).add(Vec3.directionFromRotation(0, yBodyRot).scale(0.8));
    }

    private void castFireballs(ServerLevel level, LivingEntity target) {
        level.broadcastEntityEvent(this, (byte) 4); // warden swing animation
        Vec3 from = mouth();
        Vec3 aim = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(from);
        for (int i = -1; i <= 1; i++) {
            SpellBoltEntity bolt = new SpellBoltEntity(level, this, Element.FIRE, 5, 1.8F);
            bolt.setPos(from.x, from.y, from.z);
            Vec3 dir = aim.yRot(i * 0.2F);
            bolt.shoot(dir.x, dir.y, dir.z, 1.4F, 1.0F);
            level.addFreshEntity(bolt);
        }
        playSound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.6F);
    }

    private void castFlameRing(ServerLevel level) {
        float damage = (float) (10.0 * ModConfigs.DAMAGE_MULTIPLIER.get());
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.0, 2.0, 6.0),
                e -> e != this && e.isAlive() && !(e instanceof FireSpiritEntity) && e.distanceToSqr(this) < 36.0)) {
            if (!victim.hurt(damageSources().mobAttack(this), damage)) continue;
            victim.setSecondsOnFire(6);
            Vec3 away = victim.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
            victim.push(away.x * 1.2, 0.5, away.z * 1.2);
            victim.hurtMarked = true;
        }
        for (double r = 1.5; r <= 6.0; r += 1.5) {
            for (int i = 0; i < r * 12; i++) {
                double a = Math.PI * 2 * i / (r * 12);
                level.sendParticles(ParticleTypes.FLAME, getX() + Math.cos(a) * r, getY() + 0.2, getZ() + Math.sin(a) * r, 1, 0, 0.1, 0, 0.02);
            }
        }
        playSound(SoundEvents.FIRECHARGE_USE, 3.0F, 0.5F);
    }

    private void startBeam(LivingEntity target) {
        beamTicks = BEAM_CHARGE + BEAM_FIRE;
        beamDirection = target.getEyePosition().subtract(mouth()).normalize();
        navigation.stop();
        level().broadcastEntityEvent(this, (byte) 62); // warden sonic boom animation
        playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 0.7F);
    }

    /** 1 s of gathering fire, then a beam that slowly follows the target. */
    private void tickBeam(ServerLevel level, LivingEntity target) {
        navigation.stop();
        Vec3 mouth = mouth();
        if (beamTicks > BEAM_FIRE) {
            for (int i = 0; i < 4; i++) {
                Vec3 p = mouth.add((random.nextDouble() - 0.5) * 3, (random.nextDouble() - 0.5) * 3, (random.nextDouble() - 0.5) * 3);
                Vec3 v = mouth.subtract(p).scale(0.15);
                level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1.0);
            }
        } else {
            if (beamTicks == BEAM_FIRE) playSound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 0.6F);
            Vec3 wanted = target.getEyePosition().subtract(mouth).normalize();
            beamDirection = beamDirection.scale(0.85).add(wanted.scale(0.15)).normalize();
            setYRot((float) (Mth.atan2(beamDirection.z, beamDirection.x) * Mth.RAD_TO_DEG) - 90.0F);
            yBodyRot = getYRot();
            FireBeam.fire(level, this, mouth, beamDirection, 32.0, 7.0F, beamTicks % 4 == 0);
        }
        beamTicks--;
    }

    private void leapAt(LivingEntity target) {
        Vec3 dir = target.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
        setDeltaMovement(dir.x * 1.3, 0.95, dir.z * 1.3);
        hasImpulse = true;
        leaping = true;
        leapCooldown = 140 + random.nextInt(60);
        playSound(SoundEvents.ENDER_DRAGON_FLAP, 3.0F, 0.6F);
    }

    /** The landing of a leap: a burning shockwave. */
    private void land(ServerLevel level) {
        leaping = false;
        float damage = (float) (8.0 * ModConfigs.DAMAGE_MULTIPLIER.get());
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.0, 1.5, 4.0),
                e -> e != this && e.isAlive() && !(e instanceof FireSpiritEntity))) {
            if (victim.hurt(damageSources().mobAttack(this), damage)) victim.setSecondsOnFire(4);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 3, 1.5, 0.3, 1.5, 0.0);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.2, getZ(), 60, 3.0, 0.2, 3.0, 0.05);
        playSound(SoundEvents.GENERIC_EXPLODE, 2.0F, 0.7F);
    }

    private void callSpirits(ServerLevel level, LivingEntity target) {
        calledSpirits = true;
        playSound(SoundEvents.WARDEN_ROAR, 4.0F, 1.1F);
        for (int i = 0; i < 3; i++) {
            FireSpiritEntity spirit = ModRegistry.FIRE_SPIRIT.get().create(level);
            if (spirit == null) continue;
            double a = Math.PI * 2 * i / 3;
            spirit.moveTo(getX() + Math.cos(a) * 3, getY() + 2.5, getZ() + Math.sin(a) * 3, 0, 0);
            spirit.setTarget(target);
            level.addFreshEntity(spirit);
            level.sendParticles(ParticleTypes.LAVA, spirit.getX(), spirit.getY(), spirit.getZ(), 10, 0.3, 0.3, 0.3, 0.0);
        }
    }

    // ---- death: gather, then explode ----

    @Override
    protected void tickDeath() {
        ++deathTime;
        if (level().isClientSide) return;
        ServerLevel level = (ServerLevel) level();
        float progress = deathTime / (float) DEATH_TICKS;
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.5, getZ(), 2 + (int) (progress * 20),
                0.6 + progress * 2, 1.2, 0.6 + progress * 2, 0.02 + progress * 0.1);
        if (deathTime % 10 == 0) {
            level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1.5, getZ(), 5 + (int) (progress * 15), 1.0, 1.0, 1.0, 0.0);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 4.0F, 0.6F + progress);
        }
        if (deathTime == DEATH_TICKS - 30) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 5.0F, 0.5F);
        }
        if (deathTime >= DEATH_TICKS && !isRemoved()) {
            detonate(level);
            remove(RemovalReason.KILLED);
        }
    }

    /** The final explosion: a crater 15 blocks across (config), damage and fire around, then the reward. */
    public void detonate(ServerLevel level) {
        Vec3 center = position().add(0.0, 1.0, 0.0);
        BlockPos middle = BlockPos.containing(center);
        if (ModConfigs.DEMON_CRATER.get()) {
            int r = Mth.ceil(CRATER_RADIUS);
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, -r, -r), middle.offset(r, r, r))) {
                if (pos.distToCenterSqr(center) > CRATER_RADIUS * CRATER_RADIUS) continue;
                BlockState state = level.getBlockState(pos);
                // Unbreakable blocks and blocks with contents (chests, furnaces...) survive.
                if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || level.getBlockEntity(pos) != null) continue;
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
            // Short-lived flames on the crater floor; they never spread.
            BlockState flame = ModRegistry.FIRE_TRAIL.get().defaultBlockState();
            for (int i = 0; i < 40; i++) {
                BlockPos column = middle.offset(random.nextInt(2 * r + 1) - r, 0, random.nextInt(2 * r + 1) - r);
                for (int dy = r; dy >= -r - 2; dy--) {
                    BlockPos p = column.above(dy);
                    if (level.isEmptyBlock(p) && flame.canSurvive(level, p)) {
                        level.setBlockAndUpdate(p, flame);
                        level.scheduleTick(p, flame.getBlock(), 100 + random.nextInt(100));
                        break;
                    }
                }
            }
        }
        float damage = (float) (40.0 * ModConfigs.DAMAGE_MULTIPLIER.get());
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12.0), e -> e != this && e.isAlive())) {
            double distance = victim.position().distanceTo(center);
            if (distance > 12.0) continue;
            victim.hurt(damageSources().explosion(this, this), (float) (damage * (1.0 - distance / 12.0)));
            victim.setSecondsOnFire(8);
            Vec3 away = victim.position().subtract(center).normalize().scale(2.0 * (1.0 - distance / 12.0));
            victim.push(away.x, away.y + 0.4, away.z);
            victim.hurtMarked = true;
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 4, 2.0, 2.0, 2.0, 0.0);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 300, 4.0, 3.0, 4.0, 0.3);
        level.sendParticles(ParticleTypes.LAVA, center.x, center.y, center.z, 80, 3.0, 2.0, 3.0, 0.0);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 8.0F, 0.5F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 6.0F, 0.5F);

        drop(level, center, new ItemStack(ModRegistry.FIRE_STAFF.get()), true);
        drop(level, center, new ItemStack(ModRegistry.FIRE_ESSENCE.get(), 4 + random.nextInt(5)), false);
    }

    private static void drop(ServerLevel level, Vec3 at, ItemStack stack, boolean glowing) {
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack);
        item.setDeltaMovement(0.0, 0.2, 0.0);
        item.setGlowingTag(glowing);
        level.addFreshEntity(item);
    }

    // ---- boss bar ----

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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("CalledSpirits", calledSpirits);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        calledSpirits = tag.getBoolean("CalledSpirits");
        if (hasCustomName()) bossEvent.setName(getDisplayName());
    }
}
