package com.arcanespirits.entity;

import com.arcanespirits.item.ArmorTier;
import com.arcanespirits.magic.Element;
import com.arcanespirits.magic.Spell;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The wizard of the tower on the Magic Island. Sells the mod's items for amethyst shards, restocks twice a day,
 * never leaves his tower and cannot be hurt.
 */
public class WizardEntity extends AbstractVillager {
    private static final int SCROLLS_FOR_SALE = 6;

    public WizardEntity(EntityType<? extends WizardEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.4);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    /** Dressed in amethyst wizard clothes of a random element (they never drop). */
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        Element element = Element.byIndex(level.getRandom().nextInt(Element.values().length));
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST}) {
            setItemSlot(slot, new ItemStack(ModRegistry.armor(element, ArmorTier.AMETHYST, slot)));
            setDropChance(slot, 0.0F);
        }
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isTrading() || isBaby()) return super.mobInteract(player, hand);
        if (hand == InteractionHand.MAIN_HAND) player.awardStat(Stats.TALKED_TO_VILLAGER);
        if (!level().isClientSide && !getOffers().isEmpty()) {
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private static MerchantOffer offer(int shards, Item item, int count, int maxUses) {
        return new MerchantOffer(new ItemStack(Items.AMETHYST_SHARD, shards), new ItemStack(item, count), maxUses, 2, 0.05F);
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = getOffers();
        offers.add(offer(8, ModRegistry.SPELL_BOOK.get(), 1, 4));
        offers.add(offer(2, ModRegistry.CHALK.get(), 8, 16));
        for (Element element : Element.values()) offers.add(offer(4, ModRegistry.essence(element), 2, 16));
        offers.add(offer(6, ModRegistry.MYSTIC_INGOT.get(), 2, 12));
        offers.add(offer(4, ModRegistry.MYSTIC_BRICKS_ITEM.get(), 4, 16));
        offers.add(offer(10, ModRegistry.UPGRADE_SCROLL.get(), 1, 8));
        offers.add(offer(16, ModRegistry.AWAKENING_SCROLL.get(), 1, 4));
        offers.add(offer(24, ModRegistry.BOND_CRYSTAL.get(), 1, 2));
        offers.add(offer(32, ModRegistry.RITUAL_ALTAR_ITEM.get(), 1, 1));
        // A different choice of spell scrolls in every tower.
        List<Spell> spells = new ArrayList<>(List.of(Spell.values()));
        for (int i = 0; i < SCROLLS_FOR_SALE && !spells.isEmpty(); i++) {
            Spell spell = spells.remove(random.nextInt(spells.size()));
            offers.add(offer(4 + spell.type().craftXpLevels() * 2, ModRegistry.scroll(spell), 1, 8));
        }
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp() && level() instanceof ServerLevel server) {
            server.addFreshEntity(new ExperienceOrb(server, getX(), getY() + 0.5, getZ(), 3 + random.nextInt(4)));
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 12000 == 0) getOffers().forEach(MerchantOffer::resetUses);
    }

    @Override
    public boolean showProgressBar() { return false; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) { return null; }

    @Override
    protected SoundEvent getAmbientSound() { return isTrading() ? SoundEvents.WANDERING_TRADER_TRADE : SoundEvents.WANDERING_TRADER_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.WANDERING_TRADER_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.WANDERING_TRADER_DEATH; }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean accepted) {
        return accepted ? SoundEvents.WANDERING_TRADER_YES : SoundEvents.WANDERING_TRADER_NO;
    }

    @Override
    public SoundEvent getNotifyTradeSound() { return SoundEvents.WANDERING_TRADER_YES; }
}
