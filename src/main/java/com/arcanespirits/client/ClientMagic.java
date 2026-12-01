package com.arcanespirits.client;

import com.arcanespirits.magic.Spell;
import com.arcanespirits.network.SyncMagicPacket;

/** Client copy of the player's magic data, used only for drawing. */
public final class ClientMagic {
    public static int mana = 100;
    public static int maxMana = 100;
    public static int[] levels = {1, 1, 1};
    public static int[] progress = {0, 0, 0};
    public static int[] needed = {5, 5, 5};
    private static final int[] cooldowns = new int[Spell.values().length];

    public static void accept(SyncMagicPacket p) {
        mana = p.mana();
        maxMana = p.maxMana();
        levels = p.levels();
        progress = p.progress();
        needed = p.needed();
        System.arraycopy(p.cooldowns(), 0, cooldowns, 0, Math.min(cooldowns.length, p.cooldowns().length));
    }

    public static int cooldown(Spell spell) { return cooldowns[spell.ordinal()]; }

    public static void tick() {
        for (int i = 0; i < cooldowns.length; i++) {
            if (cooldowns[i] > 0) cooldowns[i]--;
        }
    }

    private ClientMagic() {}
}
