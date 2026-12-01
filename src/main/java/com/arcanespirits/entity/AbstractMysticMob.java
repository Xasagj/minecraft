package com.arcanespirits.entity;

import com.arcanespirits.ModConfigs;
import com.arcanespirits.item.ArmorTier;
import com.arcanespirits.magic.Element;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * Common base of the mystic archer, mage, warlock and ghost. Each one belongs to an element:
 * it drops essences of that element and may wear almost broken mystic armor of it.
 */
public abstract class AbstractMysticMob extends Monster {
    private static final EntityDataAccessor<Integer> ELEMENT =
            SynchedEntityData.defineId(AbstractMysticMob.class, EntityDataSerializers.INT);
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    protected AbstractMysticMob(EntityType<? extends AbstractMysticMob> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ELEMENT, 0);
    }

    public Element element() { return Element.byIndex(entityData.get(ELEMENT)); }

    public void setElement(Element element) { entityData.set(ELEMENT, element.ordinal()); }

    protected Element chooseElement(RandomSource random) {
        return Element.byIndex(random.nextInt(Element.values().length));
    }

    /** Up to how many armor pieces it spawns with; 0 = none. */
    protected int maxArmorPieces() { return 3; }

    /** Essences dropped on death, before looting and the config multiplier. */
    public int essenceDrops(RandomSource random) { return 1 + random.nextInt(2); }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        setElement(chooseElement(level.getRandom()));
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return result;
    }

    /** 1..maxArmorPieces random pieces with only 2-10% durability left. */
    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        int max = maxArmorPieces();
        if (max <= 0) return;
        EquipmentSlot[] slots = ARMOR_SLOTS.clone();
        for (int i = slots.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            EquipmentSlot swap = slots[i];
            slots[i] = slots[j];
            slots[j] = swap;
        }
        int pieces = 1 + random.nextInt(Math.min(max, slots.length));
        float dropChance = ModConfigs.MOB_ARMOR_DROP_CHANCE.get().floatValue();
        for (int i = 0; i < pieces; i++) {
            EquipmentSlot slot = slots[i];
            ItemStack stack = new ItemStack(ModRegistry.armor(element(), ArmorTier.MYSTIC, slot));
            int maxDamage = stack.getMaxDamage();
            int left = Math.max(1, maxDamage * (2 + random.nextInt(9)) / 100);
            stack.setDamageValue(maxDamage - left);
            setItemSlot(slot, stack);
            setDropChance(slot, dropChance);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (random.nextInt(6) == 0) {
                level().addParticle(element().particle(), getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.02, 0);
            }
        } else {
            setAggressive(getTarget() != null);
        }
    }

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
}
