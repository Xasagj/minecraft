package com.arcanespirits.item;

import java.util.Locale;

/** MYSTIC is crafted from elemental ingots, AMETHYST is its upgrade on the smithing table. */
public enum ArmorTier {
    MYSTIC, AMETHYST;

    public String id() { return name().toLowerCase(Locale.ROOT); }
}
