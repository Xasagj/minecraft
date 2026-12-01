package com.arcanespirits.client;

import com.arcanespirits.item.SpellBookItem;
import com.arcanespirits.magic.Element;
import com.arcanespirits.magic.PlayerMagic;
import com.arcanespirits.magic.Spell;
import com.arcanespirits.menu.SpellBookMenu;
import com.arcanespirits.network.Network;
import com.arcanespirits.network.SelectSpellPacket;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SpellBookScreen extends AbstractContainerScreen<SpellBookMenu> {
    public SpellBookScreen(SpellBookMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 186;
        inventoryLabelY = SpellBookMenu.INVENTORY_Y - 11;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        Slot slot = hoveredSlot;
        if (slot != null && slot.index < SpellBookMenu.SPELL_SLOTS && menu.getCarried().isEmpty()) {
            graphics.renderTooltip(font, slotTooltip(Spell.byIndex(slot.index)), Optional.empty(), mouseX, mouseY);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }

    private List<Component> slotTooltip(Spell spell) {
        List<Component> lines = new ArrayList<>();
        lines.add(spell.displayName());
        lines.add(Component.translatable("tooltip.arcanespirits.mana_cost",
                spell.manaCost(ClientMagic.levels[spell.element().ordinal()])).withStyle(ChatFormatting.BLUE));
        lines.add(Component.translatable(SpellBookItem.isLearned(menu.book(), spell)
                ? "screen.arcanespirits.book.click_select" : "screen.arcanespirits.book.insert")
                .withStyle(ChatFormatting.GRAY));
        return lines;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        GuiDraw.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
        ItemStack book = menu.book();
        Spell selected = SpellBookItem.getSelected(book);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            if (slot.index >= SpellBookMenu.SPELL_SLOTS) {
                GuiDraw.slot(graphics, x, y, 0xFF5A5470);
                continue;
            }
            Spell spell = Spell.byIndex(slot.index);
            if (spell == selected) {
                graphics.fill(x - 3, y - 3, x + 19, y + 19, 0xFFFFFFFF);
            }
            GuiDraw.slot(graphics, x, y, spell.element().color());
            graphics.renderItem(new ItemStack(ModRegistry.scroll(spell)), x, y);
            if (!SpellBookItem.isLearned(book, spell)) {
                // Dim the hint icon of spells that are not learned yet.
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(x, y, x + 16, y + 16, 0xC0201C2E);
                graphics.pose().popPose();
            }
        }
        for (Element element : Element.values()) {
            int i = element.ordinal();
            int y = topPos + SpellBookMenu.SLOT_Y + i * SpellBookMenu.ROW_STEP;
            int level = ClientMagic.levels[i];
            int bar = SpellBookMenu.SLOT_X - 14;
            graphics.drawString(font, element.displayName().append(" " + level), leftPos + 8, y, 0xFFFFFFFF, true);
            graphics.fill(leftPos + 8, y + 11, leftPos + 8 + bar, y + 14, 0xFF100D1C);
            int fill = level >= PlayerMagic.MAX_LEVEL ? bar
                    : bar * ClientMagic.progress[i] / Math.max(1, ClientMagic.needed[i]);
            graphics.fill(leftPos + 8, y + 11, leftPos + 8 + fill, y + 14, element.color());
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 7, 0xFFE8D9A8, false);
        Component mana = Component.translatable("screen.arcanespirits.book.mana", ClientMagic.mana, ClientMagic.maxMana);
        graphics.drawString(font, mana, imageWidth - 8 - font.width(mana), 7, 0xFF8FA8FF, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0xFFB8B0CC, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Slot slot = hoveredSlot;
        if (slot != null && slot.index < SpellBookMenu.SPELL_SLOTS && menu.getCarried().isEmpty()) {
            Spell spell = Spell.byIndex(slot.index);
            if (SpellBookItem.isLearned(menu.book(), spell)) {
                Network.CHANNEL.sendToServer(new SelectSpellPacket(menu.hand(), spell.ordinal()));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
