package com.arcanespirits.magic;

import com.arcanespirits.ArcaneSpirits;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.level.ServerPlayer;

public final class ModAdvancements {
    public static void grant(ServerPlayer player, String name) {
        Advancement advancement = player.server.getAdvancements().getAdvancement(ArcaneSpirits.id(name));
        if (advancement == null) return;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
        if (progress.isDone()) return;
        for (String criterion : progress.getRemainingCriteria()) {
            player.getAdvancements().award(advancement, criterion);
        }
    }

    public static void checkLevels(ServerPlayer player, PlayerMagic magic) {
        int maxed = 0;
        for (Element e : Element.values()) {
            if (magic.level(e) >= PlayerMagic.MAX_LEVEL) maxed++;
        }
        if (maxed >= 1) grant(player, "element_master");
        if (maxed == Element.values().length) grant(player, "all_elements");
    }

    private ModAdvancements() {}
}
