package com.arcanespirits.entity;

import com.arcanespirits.item.EssenceItem;
import com.arcanespirits.magic.Element;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Little dragon of the magic island, fire, frost or dark. Always born small.
 * Tame: an essence (1 in 3). Feed: any meat, each piece makes a young dragon grow 10% faster and heals it.
 * Adults breed with meat, and a tamed adult breathes spell bolts of its element at whatever attacks its owner.
 * It glides instead of falling.
 */
public class MiniDragonEntity extends TamableAnimal implements RangedAttackMob {
    private static final EntityDataAccessor<Integer> ELEMENT =
            SynchedEntityData.defineId(MiniDragonEntity.class, EntityDataSerializers.INT);

    public MiniDragonEntity(EntityType<? extends MiniDragonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 3.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ELEMENT, 0);
    }

    public Element element() { return Element.byIndex(entityData.get(ELEMENT)); }

    public void setElement(Element element) { entityData.set(ELEMENT, element.ordinal()); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new BreathGoal());
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.0, 8.0F, 2.0F, false));
        goalSelector.addGoal(6, new BreedGoal(this, 1.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        setElement(Element.byIndex(level.getRandom().nextInt(Element.values().length)));
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        setBaby(true);
        return result;
    }

    public boolean isMeat(ItemStack stack) {
        FoodProperties food = stack.getFoodProperties(this);
        return stack.isEdible() && food != null && food.isMeat();
    }

    @Override
    public boolean isFood(ItemStack stack) { return isMeat(stack); }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide;
        if (!isTame()) {
            if (stack.getItem() instanceof EssenceItem) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                if (!client) {
                    if (random.nextInt(3) == 0 && !ForgeEventFactory.onAnimalTame(this, player)) {
                        tame(player);
                        navigation.stop();
                        setTarget(null);
                        setOrderedToSit(true);
                        level().broadcastEntityEvent(this, (byte) 7);
                    } else {
                        level().broadcastEntityEvent(this, (byte) 6);
                    }
                }
                return InteractionResult.sidedSuccess(client);
            }
            return super.mobInteract(player, hand);
        }
        if (!isOwner(player)) return super.mobInteract(player, hand);

        if (isMeat(stack)) {
            FoodProperties food = stack.getFoodProperties(this);
            if (isBaby()) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                ageUp(getSpeedUpSecondsWhenFeeding(-getAge()), true);
                heal(food == null ? 2.0F : food.getNutrition());
                gameEvent(net.minecraft.world.level.gameevent.GameEvent.EAT, this);
                return InteractionResult.sidedSuccess(client);
            }
            if (getHealth() < getMaxHealth()) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                heal(food == null ? 2.0F : food.getNutrition());
                return InteractionResult.sidedSuccess(client);
            }
            if (canFallInLove()) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                setInLove(player);
                return InteractionResult.sidedSuccess(client);
            }
        }
        if (!client) {
            setOrderedToSit(!isOrderedToSit());
            jumping = false;
            navigation.stop();
            setTarget(null);
        }
        return InteractionResult.sidedSuccess(client);
    }

    @Override
    public boolean canMate(Animal other) {
        return other instanceof MiniDragonEntity dragon && other != this && isTame() && dragon.isTame()
                && !isInSittingPose() && !dragon.isInSittingPose() && isInLove() && dragon.isInLove();
    }

    /** The baby takes the element of one of its parents and belongs to the same owner. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        MiniDragonEntity baby = ModRegistry.MINI_DRAGON.get().create(level);
        if (baby == null) return null;
        Element element = random.nextBoolean() || !(partner instanceof MiniDragonEntity other) ? element() : other.element();
        baby.setElement(element);
        UUID owner = getOwnerUUID();
        if (owner != null) {
            baby.setOwnerUUID(owner);
            baby.setTame(true);
        }
        return baby;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        SpellBoltEntity bolt = new SpellBoltEntity(level(), this, element(), 1, 0.7F);
        double dx = target.getX() - getX();
        double dy = target.getY(0.5) - bolt.getY();
        double dz = target.getZ() - getZ();
        bolt.shoot(dx, dy, dz, 1.2F, 3.0F);
        level().addFreshEntity(bolt);
        playSound(ModRegistry.castSound(element()), 0.8F, 1.4F);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Glide: wings slow every fall.
        Vec3 motion = getDeltaMovement();
        if (!onGround() && motion.y < -0.08) setDeltaMovement(motion.x, motion.y * 0.6, motion.z);
        if (level().isClientSide && random.nextInt(12) == 0) {
            Vec3 look = getLookAngle().scale(0.4 * getScale());
            level().addParticle(element().particle(), getX() + look.x, getEyeY(), getZ() + look.z, 0, 0.02, 0);
        }
    }

    /** Owner check by UUID, so it also works when the owner is not loaded in this level. */
    protected boolean isOwner(Player player) {
        return player.getUUID().equals(getOwnerUUID());
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Element", element().ordinal());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setElement(Element.byIndex(tag.getInt("Element")));
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.PARROT_IMITATE_ENDER_DRAGON; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PARROT_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PARROT_DEATH; }

    @Override
    protected float getSoundVolume() { return 0.6F; }

    /** Only tamed adults that are not sitting fight, and only what their owner fights. */
    private class BreathGoal extends RangedAttackGoal {
        BreathGoal() {
            super(MiniDragonEntity.this, 1.0, 40, 60, 12.0F);
        }

        @Override
        public boolean canUse() {
            return isTame() && !isBaby() && !isOrderedToSit() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !isBaby() && !isOrderedToSit() && super.canContinueToUse();
        }
    }
}
