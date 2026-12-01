package com.arcanespirits.client;

import net.minecraft.client.gui.GuiGraphics;

/** GUI backgrounds are drawn in code, so slots always line up with the menu. */
final class GuiDraw {
    static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF0E0B18);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF6B55A8);
        graphics.fill(x + 3, y + 3, x + width - 3, y + height - 3, 0xFF2A2440);
    }

    static void slot(GuiGraphics graphics, int x, int y, int border) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, border);
        graphics.fill(x, y, x + 16, y + 16, 0xFF15111F);
    }

    private GuiDraw() {}
}
