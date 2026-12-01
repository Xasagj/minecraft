package com.arcanespirits.client;

import com.arcanespirits.item.SpellBookItem;
import com.arcanespirits.magic.Spell;
import com.arcanespirits.network.Network;
import com.arcanespirits.network.SelectSpellPacket;
import com.arcanespirits.registry.ModRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Shown while the radial key is held: point at a spell and release the key (or click). */
public class RadialMenuScreen extends Screen {
    private static final int MIN_RADIUS = 70;
    private static final int DEAD_ZONE = 24;

    private final InteractionHand hand;
    private final List<Spell> spells = new ArrayList<>();
    private int hovered = -1;

    public RadialMenuScreen(InteractionHand hand, ItemStack book) {
        super(Component.translatable("screen.arcanespirits.radial"));
        this.hand = hand;
        for (Spell spell : Spell.values()) {
            if (SpellBookItem.isLearned(book, spell)) spells.add(spell);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x55000000);
        // Grows with the number of spells so the icons never overlap.
        int radius = Math.max(MIN_RADIUS, spells.size() * 7);
        int cx = width / 2;
        int cy = height / 2;
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        hovered = -1;
        if (!spells.isEmpty() && dx * dx + dy * dy > DEAD_ZONE * DEAD_ZONE) {
            // 0 = straight up, clockwise.
            double angle = Math.atan2(dx, -dy);
            if (angle < 0) angle += Math.PI * 2;
            hovered = (int) Math.round(angle / (Math.PI * 2 / spells.size())) % spells.size();
        }
        for (int i = 0; i < spells.size(); i++) {
            Spell spell = spells.get(i);
            double angle = Math.PI * 2 * i / spells.size();
            int x = cx + (int) (Math.sin(angle) * radius);
            int y = cy - (int) (Math.cos(angle) * radius);
            int half = i == hovered ? 16 : 13;
            graphics.fill(x - half, y - half, x + half, y + half, spell.element().color());
            graphics.fill(x - half + 2, y - half + 2, x + half - 2, y + half - 2, 0xEE1A1626);
            graphics.renderItem(new ItemStack(ModRegistry.scroll(spell)), x - 8, y - 8);
        }
        if (spells.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("message.arcanespirits.no_spell"), cx, cy, 0xFFFFFF);
        } else if (hovered >= 0) {
            Spell spell = spells.get(hovered);
            int level = ClientMagic.levels[spell.element().ordinal()];
            graphics.drawCenteredString(font, spell.displayName(), cx, cy - 10, 0xFFFFFF);
            graphics.drawCenteredString(font,
                    Component.translatable("tooltip.arcanespirits.mana_cost", spell.manaCost(level)), cx, cy + 2, 0x8FA8FF);
        }
    }

    private void choose() {
        if (hovered >= 0 && hovered < spells.size()) {
            Network.CHANNEL.sendToServer(new SelectSpellPacket(hand, spells.get(hovered).ordinal()));
        }
        onClose();
    }

    @Override
    public void tick() {
        InputConstants.Key key = ClientSetup.RADIAL_KEY.getKey();
        if (key.getType() == InputConstants.Type.KEYSYM && key.getValue() != InputConstants.UNKNOWN.getValue()
                && !InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key.getValue())) {
            choose();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        choose();
        return true;
    }
}
