package com.arcanespirits.entity;

import com.arcanespirits.ModConfigs;
import com.arcanespirits.magic.Element;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Lasting area of a STORM spell: Fire Rain burns, Blizzard slows and freezes, Void Rift pulls everything to its center.
 * Never changes blocks.
 */
public class SpellZoneEntity extends Entity {
    private static final EntityDataAccessor<Integer> ELEMENT =
            SynchedEntityData.defineId(SpellZoneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(SpellZoneEntity.class, EntityDataSerializers.FLOAT);
    private static final int PULSE_TICKS = 10;

    @Nullable
    private UUID ownerId;
    private int spellLevel = 1;
    private float power = 1.0F;
    private int duration = 100;
    private int age;

    public SpellZoneEntity(EntityType<? extends SpellZoneEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public SpellZoneEntity(Level level, @Nullable LivingEntity owner, Element element, int spellLevel, float power,
                           float radius, int duration) {
        this(ModRegistry.SPELL_ZONE.get(), level);
        this.ownerId = owner == null ? null : owner.getUUID();
        this.spellLevel = spellLevel;
        this.power = power;
        this.duration = duration;
        entityData.set(ELEMENT, element.ordinal());
        entityData.set(RADIUS, radius);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ELEMENT, 0);
        entityData.define(RADIUS, 4.0F);
    }

    public Element element() { return Element.byIndex(entityData.get(ELEMENT)); }
    public float radius() { return entityData.get(RADIUS); }

    @Nullable
    private LivingEntity owner() {
        if (ownerId != null && level() instanceof ServerLevel server && server.getEntity(ownerId) instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientParticles();
            return;
        }
        if (++age > duration) {
            discard();
            return;
        }
        List<LivingEntity> victims = victims();
        if (element() == Element.DARK) pull(victims);
        if (age % PULSE_TICKS == 0) pulse(victims);
    }

    /** Living entities inside the cylinder that this zone may hurt. */
    private List<LivingEntity> victims() {
        LivingEntity owner = owner();
        float r = radius();
        AABB box = new AABB(getX() - r, getY() - 1.0, getZ() - r, getX() + r, getY() + 3.0, getZ() + r);
        return level().getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (!e.isAlive() || e.isSpectator() || e == owner) return false;
            double dx = e.getX() - getX();
            double dz = e.getZ() - getZ();
            if (dx * dx + dz * dz > r * r) return false;
            if (owner == null) return true;
            if (e.isAlliedTo(owner)) return false;
            if (owner instanceof Player attacker) {
                return !(e instanceof Player victim) || attacker.canHarmPlayer(victim);
            }
            // A zone of a monster only hurts players and the monster's own target.
            return e instanceof Player || (owner instanceof Mob mob && mob.getTarget() == e);
        });
    }

    private void pulse(List<LivingEntity> victims) {
        Element element = element();
        double base = switch (element) {
            case FIRE -> 3.0;
            case FROST -> 2.0;
            case DARK -> 2.5;
        };
        float damage = (float) (base * (1.0 + 0.08 * (spellLevel - 1)) * power * ModConfigs.DAMAGE_MULTIPLIER.get());
        LivingEntity owner = owner();
        for (LivingEntity victim : victims) {
            if (!victim.hurt(damageSources().indirectMagic(this, owner), damage)) continue;
            switch (element) {
                case FIRE -> victim.setSecondsOnFire(3);
                case FROST -> {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), owner);
                    victim.setTicksFrozen(Math.min(300, victim.getTicksFrozen() + 60));
                }
                case DARK -> victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0), owner);
            }
        }
        if (level() instanceof ServerLevel server) {
            float r = radius();
            double x = getX() + (random.nextDouble() * 2 - 1) * r * 0.7;
            double z = getZ() + (random.nextDouble() * 2 - 1) * r * 0.7;
            switch (element) {
                case FIRE -> {
                    server.sendParticles(ParticleTypes.LAVA, x, getY() + 0.2, z, 6, 0.4, 0.1, 0.4, 0.0);
                    server.sendParticles(ParticleTypes.FLAME, x, getY() + 0.2, z, 12, 0.5, 0.2, 0.5, 0.05);
                    server.playSound(null, x, getY(), z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.5F, 0.6F);
                }
                case FROST -> server.playSound(null, getX(), getY(), getZ(), SoundEvents.POWDER_SNOW_STEP,
                        SoundSource.PLAYERS, 1.0F, 0.6F);
                case DARK -> server.playSound(null, getX(), getY(), getZ(), SoundEvents.PORTAL_AMBIENT,
                        SoundSource.PLAYERS, 0.4F, 1.6F);
            }
        }
    }

    private void pull(List<LivingEntity> victims) {
        for (LivingEntity victim : victims) {
            Vec3 toCenter = new Vec3(getX() - victim.getX(), 0.0, getZ() - victim.getZ());
            if (toCenter.lengthSqr() < 0.25) continue;
            victim.setDeltaMovement(victim.getDeltaMovement().add(toCenter.normalize().scale(0.07)));
            victim.hurtMarked = true;
        }
    }

    private void clientParticles() {
        float r = radius();
        Element element = element();
        for (int i = 0; i < 6; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = Math.sqrt(random.nextDouble()) * r;
            double x = getX() + Math.cos(angle) * distance;
            double z = getZ() + Math.sin(angle) * distance;
            switch (element) {
                case FIRE -> level().addParticle(ParticleTypes.FLAME, x, getY() + 3.0, z, 0, -0.25, 0);
                case FROST -> level().addParticle(ParticleTypes.SNOWFLAKE, x, getY() + 2.5, z,
                        (random.nextDouble() - 0.5) * 0.2, -0.15, (random.nextDouble() - 0.5) * 0.2);
                case DARK -> level().addParticle(ParticleTypes.REVERSE_PORTAL, x, getY() + 0.2, z,
                        (getX() - x) * 0.05, 0.02, (getZ() - z) * 0.05);
            }
        }
        // Outline of the zone.
        double angle = tickCount * 0.35;
        for (int i = 0; i < 4; i++) {
            double a = angle + i * Math.PI / 2;
            level().addParticle(element.particle(), getX() + Math.cos(a) * r, getY() + 0.1, getZ() + Math.sin(a) * r, 0, 0, 0);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        entityData.set(ELEMENT, tag.getInt("Element"));
        entityData.set(RADIUS, tag.contains("Radius") ? tag.getFloat("Radius") : 4.0F);
        spellLevel = Math.max(1, tag.getInt("SpellLevel"));
        power = tag.contains("Power") ? tag.getFloat("Power") : 1.0F;
        duration = tag.getInt("Duration");
        age = tag.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putInt("Element", element().ordinal());
        tag.putFloat("Radius", radius());
        tag.putInt("SpellLevel", spellLevel);
        tag.putFloat("Power", power);
        tag.putInt("Duration", duration);
        tag.putInt("Age", age);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
