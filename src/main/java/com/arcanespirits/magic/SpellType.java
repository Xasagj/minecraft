package com.arcanespirits.magic;

public enum SpellType {
    ATTACK(1), SHIELD(2), TELEPORT(3);

    private final int craftXpLevels;

    SpellType(int craftXpLevels) { this.craftXpLevels = craftXpLevels; }

    public int craftXpLevels() { return craftXpLevels; }
}
