package com.arcanespirits.magic;

import com.arcanespirits.ModConfigs;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** Order matters: index = element * 3 + type. */
public enum Spell {
    FIREBALL(Element.FIRE, SpellType.ATTACK, 20, 40),
    FLAME_SHIELD(Element.FIRE, SpellType.SHIELD, 20, 100),
    FIRE_STEP(Element.FIRE, SpellType.TELEPORT, 30, 60),
    ICE_ARROW(Element.FROST, SpellType.ATTACK, 15, 40),
    ICE_ARMOR(Element.FROST, SpellType.SHIELD, 15, 100),
    FROST_DASH(Element.FROST, SpellType.TELEPORT, 30, 70),
    DARK_ARROW(Element.DARK, SpellType.ATTACK, 25, 50),
    SHADOW_VEIL(Element.DARK, SpellType.SHIELD, 25, 100),
    SHADOW_STEP(Element.DARK, SpellType.TELEPORT, 30, 80);

    private final Element element;
    private final SpellType type;
    private final int defaultCost;
    private final int defaultCooldown;

    Spell(Element element, SpellType type, int cost, int cooldown) {
        this.element = element;
        this.type = type;
        this.defaultCost = cost;
        this.defaultCooldown = cooldown;
    }

    public Element element() { return element; }
    public SpellType type() { return type; }
    public int defaultCost() { return defaultCost; }
    public int defaultCooldown() { return defaultCooldown; }
    public String id() { return name().toLowerCase(Locale.ROOT); }

    public MutableComponent displayName() {
        return Component.translatable("spell.arcanespirits." + id()).withStyle(element.format());
    }

    /** -3% per element level above 1. */
    public int manaCost(int level) {
        double cost = ModConfigs.COSTS.get(this).get() * (1.0 - 0.03 * (level - 1))
                * ModConfigs.MANA_COST_MULTIPLIER.get();
        return Math.max(0, (int) Math.ceil(cost - 1.0E-6));
    }

    public int cooldownTicks(int level) {
        int ticks = ModConfigs.COOLDOWNS.get(this).get();
        if (type == SpellType.TELEPORT && level >= 10 && ModConfigs.EMPOWERED_SPELLS.get()) {
            ticks = ticks * 3 / 4;
        }
        return ticks;
    }

    public static Spell of(Element element, SpellType type) {
        return values()[element.ordinal() * 3 + type.ordinal()];
    }

    public static Spell byIndex(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
