package com.arcanespirits.menu;

import com.arcanespirits.item.ScrollItem;
import com.arcanespirits.item.SpellBookItem;
import com.arcanespirits.magic.Spell;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One slot per spell (row = element, column = spell type). A scroll put into its slot is consumed and learned forever. */
public class SpellBookMenu extends AbstractContainerMenu {
    public static final int SPELL_SLOTS = Spell.values().length;
    public static final int SLOT_X = 66;
    public static final int SLOT_Y = 24;
    public static final int COLUMN_STEP = 21;
    public static final int ROW_STEP = 22;
    public static final int INVENTORY_Y = 104;

    private final InteractionHand hand;
    private final Inventory inventory;
    private final SimpleContainer container = new SimpleContainer(SPELL_SLOTS);

    public SpellBookMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, buf.readEnum(InteractionHand.class));
    }

    public SpellBookMenu(int id, Inventory inventory, InteractionHand hand) {
        super(ModRegistry.SPELL_BOOK_MENU.get(), id);
        this.hand = hand;
        this.inventory = inventory;
        // Slot index = spell ordinal, so quick-move and the screen can find a spell's slot directly.
        for (int i = 0; i < SPELL_SLOTS; i++) {
            Spell spell = Spell.byIndex(i);
            addSlot(new ScrollSlot(i, slotX(spell), slotY(spell), spell));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
    }

    public static int slotX(Spell spell) { return SLOT_X + spell.type().ordinal() * COLUMN_STEP; }

    public static int slotY(Spell spell) { return SLOT_Y + spell.element().ordinal() * ROW_STEP; }

    public InteractionHand hand() { return hand; }

    public ItemStack book() {
        return inventory.player.getItemInHand(hand);
    }

    private class ScrollSlot extends Slot {
        private final Spell spell;

        ScrollSlot(int index, int x, int y, Spell spell) {
            super(SpellBookMenu.this.container, index, x, y);
            this.spell = spell;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof ScrollItem scroll && scroll.spell() == spell
                    && !SpellBookItem.isLearned(book(), spell);
        }

        @Override
        public int getMaxStackSize() { return 1; }

        @Override
        public void setChanged() {
            super.setChanged();
            Player player = SpellBookMenu.this.inventory.player;
            ItemStack stack = getItem();
            if (player.level().isClientSide || stack.isEmpty()) return;
            if (book().getItem() instanceof SpellBookItem && mayPlace(stack)) {
                SpellBookItem.learn(book(), spell);
                set(ItemStack.EMPTY);
                player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE,
                        SoundSource.PLAYERS, 1.0F, 1.2F);
            }
        }
    }

    /** The open book itself must not be moved while its menu is open. */
    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (hand == InteractionHand.MAIN_HAND) {
            if (slotId >= 0 && slotId < slots.size()) {
                Slot slot = slots.get(slotId);
                if (slot.container == inventory && slot.getContainerSlot() == inventory.selected) return;
            }
            if (type == ClickType.SWAP && button == inventory.selected) return;
        } else if (type == ClickType.SWAP && button == Inventory.SLOT_OFFHAND) {
            return;
        }
        super.clicked(slotId, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index < SPELL_SLOTS || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        if (stack.getItem() instanceof ScrollItem scroll) {
            Slot target = slots.get(scroll.spell().ordinal());
            if (!target.hasItem() && target.mayPlace(stack)) {
                target.set(stack.split(1));
                slot.setChanged();
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getItemInHand(hand).getItem() instanceof SpellBookItem;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        clearContainer(player, container);
    }
}
