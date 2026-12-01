package com.arcanespirits.magic;

import com.arcanespirits.ModConfigs;
import net.minecraft.nbt.CompoundTag;

/** Server-side magic data of one player. */
public class PlayerMagic {
    public static final int MAX_LEVEL = 10;

    private float mana = -1; // -1 = not initialised yet, filled on first use
    private final int[] levels = {1, 1, 1};
    private final int[] progress = new int[3];
    private final int[] orbs = new int[3];
    private final long[] cooldownEnd = new long[Spell.values().length];
    private Element active = Element.FIRE;
    private long combatUntil;

    private Element shield;
    private long shieldEnd;
    private float shieldAmount;
    private float shieldBaseline;
    private int shieldLevel;

    public int maxMana() {
        int base = ModConfigs.BASE_MANA.get();
        int bonus = Math.max(0, ModConfigs.MAX_MANA.get() - base);
        int gained = levels[0] + levels[1] + levels[2] - 3;
        return base + bonus * gained / (3 * (MAX_LEVEL - 1));
    }

    public float mana() {
        if (mana < 0) mana = maxMana();
        return mana;
    }

    public void setMana(float value) { mana = Math.max(0, Math.min(maxMana(), value)); }

    public int level(Element e) { return levels[e.ordinal()]; }
    public int progress(Element e) { return progress[e.ordinal()]; }
    public int progressNeeded(Element e) { return level(e) * ModConfigs.PROGRESS_PER_LEVEL.get(); }

    public void setLevel(Element e, int level) {
        float current = mana();
        levels[e.ordinal()] = Math.max(1, Math.min(MAX_LEVEL, level));
        progress[e.ordinal()] = 0;
        setMana(current);
    }

    /** Counts one experience orb for the active element. Returns true on level up. */
    public boolean addOrb() {
        int i = active.ordinal();
        if (levels[i] >= MAX_LEVEL) return false;
        if (++orbs[i] < ModConfigs.ORBS_PER_PROGRESS.get()) return false;
        orbs[i] = 0;
        if (++progress[i] < progressNeeded(active)) return false;
        progress[i] = 0;
        levels[i]++;
        return true;
    }

    public Element active() { return active; }
    public void setActive(Element e) { active = e; }

    public int cooldownLeft(Spell s, long now) {
        long left = cooldownEnd[s.ordinal()] - now;
        // The upper bound protects against game time going backwards (copied player data).
        return left <= 0 || left > 72000 ? 0 : (int) left;
    }

    public void setCooldown(Spell s, long end) { cooldownEnd[s.ordinal()] = end; }

    public void markCombat(long now) { combatUntil = now + 100; }
    public boolean inCombat(long now) { return now < combatUntil && combatUntil - now <= 100; }

    public Element shield() { return shield; }
    public long shieldEnd() { return shieldEnd; }
    public float shieldAmount() { return shieldAmount; }
    public float shieldBaseline() { return shieldBaseline; }
    public int shieldLevel() { return shieldLevel; }

    public void startShield(Element e, long end, float amount, float baseline, int level) {
        shield = e;
        shieldEnd = end;
        shieldAmount = amount;
        shieldBaseline = baseline;
        shieldLevel = level;
    }

    public void clearShield() {
        shield = null;
        shieldAmount = 0;
        shieldBaseline = 0;
    }

    /** Keeps progression after death; temporary effects are dropped. */
    public void copyFrom(PlayerMagic other, boolean death) {
        load(other.save());
        if (death) {
            clearShield();
            mana = -1;
        }
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Mana", mana);
        tag.putIntArray("Levels", levels.clone());
        tag.putIntArray("Progress", progress.clone());
        tag.putIntArray("Orbs", orbs.clone());
        tag.putLongArray("Cooldowns", cooldownEnd.clone());
        tag.putInt("Active", active.ordinal());
        if (shield != null) {
            tag.putInt("Shield", shield.ordinal());
            tag.putLong("ShieldEnd", shieldEnd);
            tag.putFloat("ShieldAmount", shieldAmount);
            tag.putFloat("ShieldBaseline", shieldBaseline);
            tag.putInt("ShieldLevel", shieldLevel);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        mana = tag.contains("Mana") ? tag.getFloat("Mana") : -1;
        int[] l = tag.getIntArray("Levels");
        int[] p = tag.getIntArray("Progress");
        int[] o = tag.getIntArray("Orbs");
        for (int i = 0; i < 3; i++) {
            levels[i] = i < l.length ? Math.max(1, Math.min(MAX_LEVEL, l[i])) : 1;
            progress[i] = i < p.length ? p[i] : 0;
            orbs[i] = i < o.length ? o[i] : 0;
        }
        long[] c = tag.getLongArray("Cooldowns");
        for (int i = 0; i < cooldownEnd.length; i++) cooldownEnd[i] = i < c.length ? c[i] : 0;
        active = Element.byIndex(tag.getInt("Active"));
        if (tag.contains("Shield")) {
            startShield(Element.byIndex(tag.getInt("Shield")), tag.getLong("ShieldEnd"),
                    tag.getFloat("ShieldAmount"), tag.getFloat("ShieldBaseline"), tag.getInt("ShieldLevel"));
        } else {
            clearShield();
        }
    }
}
