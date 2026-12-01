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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/** Projectile of all three attack spells, also shot by mystic mages and warlocks. */
public class SpellBoltEntity extends ThrowableProjectile implements ItemSupplier {
    private static final EntityDataAccessor<Integer> ELEMENT =
            SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.INT);
    private int spellLevel = 1;
    /** Extra damage multiplier, e.g. from elemental armor. */
    private float power = 1.0F;

    public SpellBoltEntity(EntityType<? extends SpellBoltEntity> type, Level level) {
        super(type, level);
    }

    public SpellBoltEntity(Level level, LivingEntity owner, Element element, int spellLevel) {
        this(level, owner, element, spellLevel, 1.0F);
    }

    public SpellBoltEntity(Level level, LivingEntity owner, Element element, int spellLevel, float power) {
        super(ModRegistry.SPELL_BOLT.get(), owner, level);
        this.spellLevel = spellLevel;
        this.power = power;
        entityData.set(ELEMENT, element.ordinal());
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ELEMENT, 0);
    }

    public Element element() { return Element.byIndex(entityData.get(ELEMENT)); }

    @Override
    public ItemStack getItem() {
        return new ItemStack(switch (element()) {
            case FIRE -> Items.FIRE_CHARGE;
            case FROST -> ModRegistry.FROST_ESSENCE.get();
            case DARK -> ModRegistry.DARK_ESSENCE.get();
        });
    }

    @Override
    protected float getGravity() { return 0.0F; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 3; i++) {
                level().addParticle(element().particle(), getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0, 0);
            }
        } else if (tickCount > 60) {
            discard();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server) {
            Entity direct = result instanceof EntityHitResult hit ? hit.getEntity() : null;
            if (spellLevel >= 10 && ModConfigs.EMPOWERED_SPELLS.get()) splash(direct);
            server.sendParticles(element().particle(), getX(), getY(), getZ(), 25, 0.3, 0.3, 0.3, 0.08);
            server.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 5, 0.2, 0.2, 0.2, 0.02);
            discard();
        }
    }

    /** A pet's bolt flies through its owner. */
    @Override
    protected boolean canHitEntity(Entity target) {
        if (getOwner() instanceof TamableAnimal pet && target instanceof LivingEntity living && pet.isOwnedBy(living)) {
            return false;
        }
        return super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!level().isClientSide) applyHit(result.getEntity(), 1.0F);
    }

    private void splash(@Nullable Entity direct) {
        Entity owner = getOwner();
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.0),
                e -> e != direct && e != owner && e.isAlive() && (owner == null || !e.isAlliedTo(owner)))) {
            applyHit(victim, 0.5F);
        }
    }

    private void applyHit(Entity target, float factor) {
        Entity owner = getOwner();
        if (target instanceof Player victim && owner instanceof Player attacker && !attacker.canHarmPlayer(victim)) return;
        Element element = element();
        double base = element == Element.FIRE ? 6.0 : 5.0;
        // +8% per element level above 1.
        float amount = (float) (base * (1.0 + 0.08 * (spellLevel - 1)) * ModConfigs.DAMAGE_MULTIPLIER.get()) * power * factor;
        DamageSource source = damageSources().indirectMagic(this, owner);
        if (!target.hurt(source, amount)) return;
        boolean empowered = spellLevel >= 5 && ModConfigs.EMPOWERED_SPELLS.get();
        if (element == Element.FIRE) {
            target.setSecondsOnFire(empowered ? 7 : 4);
        } else if (target instanceof LivingEntity living) {
            if (element == Element.FROST) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, empowered ? 140 : 80, empowered ? 2 : 1), owner);
            } else {
                living.addEffect(new MobEffectInstance(MobEffects.WITHER, empowered ? 140 : 80, empowered ? 1 : 0), owner);
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Element", element().ordinal());
        tag.putInt("SpellLevel", spellLevel);
        tag.putFloat("Power", power);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ELEMENT, tag.getInt("Element"));
        spellLevel = Math.max(1, tag.getInt("SpellLevel"));
        power = tag.contains("Power") ? tag.getFloat("Power") : 1.0F;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
