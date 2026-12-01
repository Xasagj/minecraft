package com.arcanespirits.client;

import com.arcanespirits.item.ScrollItem;
import com.arcanespirits.item.SpellBookItem;
import com.arcanespirits.magic.Spell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Mana bar above the right half of the hotbar, stacked with the vanilla food and air bars. */
public final class ManaOverlay {
    public static final IGuiOverlay INSTANCE = ManaOverlay::render;

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        ItemStack main = mc.player.getMainHandItem();
        ItemStack off = mc.player.getOffhandItem();
        boolean holding = isMagicItem(main) || isMagicItem(off);
        if (!holding && ClientMagic.mana >= ClientMagic.maxMana) return;

        int x = width / 2 + 10;
        int y = height - gui.rightHeight;
        gui.rightHeight += 10;
        int barWidth = 81;
        int filled = ClientMagic.maxMana <= 0 ? 0 : (barWidth - 2) * ClientMagic.mana / ClientMagic.maxMana;
        graphics.fill(x, y, x + barWidth, y + 9, 0xFF14102A);
        graphics.fillGradient(x + 1, y + 1, x + 1 + filled, y + 8, 0xFF7B6CFF, 0xFF3A2BB8);
        String text = ClientMagic.mana + "/" + ClientMagic.maxMana;
        graphics.pose().pushPose();
        graphics.pose().translate(x + barWidth / 2.0F, y + 2.0F, 0);
        graphics.pose().scale(0.75F, 0.75F, 1.0F);
        graphics.drawString(mc.font, text, -mc.font.width(text) / 2, 0, 0xFFFFFFFF, true);
        graphics.pose().popPose();

        ItemStack book = main.getItem() instanceof SpellBookItem ? main : off;
        if (book.getItem() instanceof SpellBookItem) {
            Spell selected = SpellBookItem.getSelected(book);
            if (selected != null) {
                MutableComponent label = selected.displayName();
                int cooldown = ClientMagic.cooldown(selected);
                if (cooldown > 0) label.append(" " + String.format("%.1f", cooldown / 20.0F));
                // The top left corner never collides with hotbar texts.
                graphics.drawString(mc.font, label, 6, 6, 0xFFFFFFFF, true);
            }
        }
    }

    private static boolean isMagicItem(ItemStack stack) {
        return stack.getItem() instanceof SpellBookItem || stack.getItem() instanceof ScrollItem;
    }

    private ManaOverlay() {}
}
