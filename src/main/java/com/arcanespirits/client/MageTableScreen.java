package com.arcanespirits.client;

import com.arcanespirits.magic.Spell;
import com.arcanespirits.magic.SpellType;
import com.arcanespirits.menu.MageTableMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.Locale;

public class MageTableScreen extends AbstractContainerScreen<MageTableMenu> {
    private final Button[] buttons = new Button[SpellType.values().length];

    public MageTableScreen(MageTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 186;
        inventoryLabelY = MageTableMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        for (SpellType type : SpellType.values()) {
            int i = type.ordinal();
            buttons[i] = addRenderableWidget(Button.builder(Component.empty(),
                            b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i))
                    .bounds(leftPos + 40, topPos + 18 + i * 22, 96, 20).build());
        }
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        for (SpellType type : SpellType.values()) {
            Button button = buttons[type.ordinal()];
            Spell spell = menu.spellFor(type);
            Component name = Component.translatable("screen.arcanespirits.table." + type.name().toLowerCase(Locale.ROOT));
            button.setMessage(name.copy().append(" (" + type.craftXpLevels() + ")"));
            boolean enoughXp = minecraft.player.getAbilities().instabuild
                    || minecraft.player.experienceLevel >= type.craftXpLevels();
            button.active = spell != null && menu.hasPaper() && menu.outputAccepts(spell) && enoughXp;
            button.setTooltip(spell == null ? null : Tooltip.create(
                    Component.translatable("screen.arcanespirits.table.result", spell.displayName(), type.craftXpLevels())));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        GuiDraw.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            GuiDraw.slot(graphics, leftPos + slot.x, topPos + slot.y,
                    slot.index == MageTableMenu.OUTPUT ? 0xFFE8D9A8 : 0xFF5A5470);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, 0xFFE8D9A8, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0xFFB8B0CC, false);
    }
}
