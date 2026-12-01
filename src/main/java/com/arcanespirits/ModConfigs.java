package com.arcanespirits;

import com.arcanespirits.magic.Spell;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.Map;

public final class ModConfigs {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER, SHIELD_MULTIPLIER, MANA_COST_MULTIPLIER,
            MANA_REGEN_MULTIPLIER, DROP_MULTIPLIER, BONUS_ESSENCE_CHANCE, ARMOR_PIECE_BONUS, UPGRADED_PIECE_BONUS,
            ALTAR_DUNGEON_CHANCE, ALTAR_VILLAGE_CHANCE, MOB_ARMOR_DROP_CHANCE;
    public static final ForgeConfigSpec.IntValue BASE_MANA, MAX_MANA, REGEN_IN_COMBAT, REGEN_OUT_OF_COMBAT,
            ORBS_PER_PROGRESS, PROGRESS_PER_LEVEL, TELEPORT_CRAFT_LEVEL;
    public static final ForgeConfigSpec.BooleanValue EMPOWERED_SPELLS, DEMON_CRATER;
    public static final Map<Spell, ForgeConfigSpec.IntValue> COSTS = new EnumMap<>(Spell.class);
    public static final Map<Spell, ForgeConfigSpec.IntValue> COOLDOWNS = new EnumMap<>(Spell.class);

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("multipliers");
        DAMAGE_MULTIPLIER = b.comment("Spell damage multiplier").defineInRange("damage", 1.0, 0.0, 100.0);
        SHIELD_MULTIPLIER = b.comment("Shield strength multiplier").defineInRange("shield", 1.0, 0.0, 100.0);
        MANA_COST_MULTIPLIER = b.comment("Mana cost multiplier").defineInRange("manaCost", 1.0, 0.0, 10.0);
        MANA_REGEN_MULTIPLIER = b.comment("Mana regeneration multiplier").defineInRange("manaRegen", 1.0, 0.0, 100.0);
        DROP_MULTIPLIER = b.comment("Essence drop multiplier").defineInRange("essenceDrop", 1.0, 0.0, 64.0);
        BONUS_ESSENCE_CHANCE = b.comment("Chance for blaze / stray / wither skeleton to drop an essence")
                .defineInRange("bonusEssenceChance", 0.05, 0.0, 1.0);
        b.pop();
        b.push("mana");
        BASE_MANA = b.defineInRange("baseMana", 100, 1, 10000);
        MAX_MANA = b.comment("Mana capacity when all three elements are level 10").defineInRange("maxMana", 120, 1, 10000);
        REGEN_IN_COMBAT = b.comment("Mana per second in combat").defineInRange("regenInCombat", 1, 0, 1000);
        REGEN_OUT_OF_COMBAT = b.comment("Mana per second out of combat").defineInRange("regenOutOfCombat", 3, 0, 1000);
        b.pop();
        b.push("progression");
        ORBS_PER_PROGRESS = b.comment("Experience orbs per 1 point of element progress").defineInRange("orbsPerProgress", 3, 1, 1000);
        PROGRESS_PER_LEVEL = b.comment("Level N -> N+1 needs N * this many points").defineInRange("progressPerLevel", 5, 1, 1000);
        EMPOWERED_SPELLS = b.comment("Unlock empowered spells at levels 5 and 10").define("empoweredSpells", true);
        TELEPORT_CRAFT_LEVEL = b.comment("Element level required to craft teleport scrolls (1 = no requirement)")
                .defineInRange("teleportScrollCraftLevel", 1, 1, 10);
        b.pop();
        b.push("armor");
        ARMOR_PIECE_BONUS = b.comment("Per mystic armor piece: spell damage bonus and mana cost reduction of its element")
                .defineInRange("mysticPieceBonus", 0.04, 0.0, 0.25);
        UPGRADED_PIECE_BONUS = b.comment("Same for an amethyst (upgraded) armor piece")
                .defineInRange("amethystPieceBonus", 0.07, 0.0, 0.25);
        MOB_ARMOR_DROP_CHANCE = b.comment("Chance for each armor piece worn by a mystic archer, mage or warlock to drop")
                .defineInRange("mobArmorDropChance", 0.12, 0.0, 1.0);
        b.pop();
        b.push("ritual");
        ALTAR_DUNGEON_CHANCE = b.comment("Chance to find a Ritual Altar in a dungeon chest")
                .defineInRange("altarDungeonChance", 0.3, 0.0, 1.0);
        ALTAR_VILLAGE_CHANCE = b.comment("Chance to find a Ritual Altar in a village house or temple chest")
                .defineInRange("altarVillageChance", 0.12, 0.0, 1.0);
        b.pop();
        b.push("bosses");
        DEMON_CRATER = b.comment("The demon's death explosion digs a crater 15 blocks across (chests and unbreakable blocks survive)")
                .define("demonCrater", true);
        b.pop();
        b.push("spells");
        for (Spell s : Spell.values()) {
            b.push(s.id());
            COSTS.put(s, b.defineInRange("manaCost", s.defaultCost(), 0, 10000));
            COOLDOWNS.put(s, b.comment("Cooldown in ticks (20 = 1 second)").defineInRange("cooldownTicks", s.defaultCooldown(), 0, 72000));
            b.pop();
        }
        b.pop();
        SPEC = b.build();
    }

    private ModConfigs() {}
}
