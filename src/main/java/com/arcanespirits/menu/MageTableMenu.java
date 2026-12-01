package com.arcanespirits.menu;

import com.arcanespirits.ModConfigs;
import com.arcanespirits.item.EssenceItem;
import com.arcanespirits.magic.MagicCapability;
import com.arcanespirits.magic.PlayerMagic;
import com.arcanespirits.magic.Spell;
import com.arcanespirits.magic.SpellType;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * Paper + essence + experience levels = spell scroll (menu button id = SpellType ordinal).
 * Paper + amethyst shard = upgrade scroll for the ritual (button id UPGRADE_BUTTON).
 */
public class MageTableMenu extends AbstractContainerMenu {
    public static final int PAPER = 0;
    public static final int ESSENCE = 1;
    public static final int OUTPUT = 2;
    public static final int INVENTORY_Y = 120;
    public static final int UPGRADE_BUTTON = 10;
    public static final int UPGRADE_XP_LEVELS = 3;

    private final ContainerLevelAccess access;
    private final SimpleContainer container = new SimpleContainer(3);

    public MageTableMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public MageTableMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModRegistry.MAGE_TABLE_MENU.get(), id);
        this.access = access;
        addSlot(new Slot(container, PAPER, 17, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) { return stack.is(Items.PAPER); }
        });
        addSlot(new Slot(container, ESSENCE, 17, 62) {
            @Override
            public boolean mayPlace(ItemStack stack) { return isIngredient(stack); }
        });
        addSlot(new Slot(container, OUTPUT, 143, 48) {
            @Override
            public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
    }

    /** The spell the given button would create with the current essence, or null. */
    @Nullable
    public Spell spellFor(SpellType type) {
        return slots.get(ESSENCE).getItem().getItem() instanceof EssenceItem essence
                ? Spell.of(essence.element(), type) : null;
    }

    public static boolean isIngredient(ItemStack stack) {
        return stack.getItem() instanceof EssenceItem || stack.is(Items.AMETHYST_SHARD);
    }

    public boolean hasPaper() { return slots.get(PAPER).hasItem(); }

    /** Amethyst in the ingredient slot switches the table to the upgrade scroll. */
    public boolean hasAmethyst() { return slots.get(ESSENCE).getItem().is(Items.AMETHYST_SHARD); }

    public boolean outputAccepts(Spell spell) {
        return outputAccepts(ModRegistry.scroll(spell));
    }

    public boolean outputAccepts(Item item) {
        ItemStack out = slots.get(OUTPUT).getItem();
        return out.isEmpty() || (out.is(item) && out.getCount() < out.getMaxStackSize());
    }

    public boolean canCraftUpgrade(Player player) {
        return hasPaper() && hasAmethyst() && outputAccepts(ModRegistry.UPGRADE_SCROLL.get())
                && (player.getAbilities().instabuild || player.experienceLevel >= UPGRADE_XP_LEVELS);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == UPGRADE_BUTTON) return craftUpgrade(player);
        if (id < 0 || id >= SpellType.values().length) return false;
        SpellType type = SpellType.values()[id];
        Spell spell = spellFor(type);
        if (spell == null || !hasPaper() || !outputAccepts(spell)) return false;
        boolean creative = player.getAbilities().instabuild;
        if (!creative && player.experienceLevel < type.craftXpLevels()) return false;
        if (player.level().isClientSide) return true;

        if (!creative && type == SpellType.TELEPORT) {
            int required = ModConfigs.TELEPORT_CRAFT_LEVEL.get();
            PlayerMagic magic = MagicCapability.get(player);
            if (magic != null && magic.level(spell.element()) < required) {
                player.displayClientMessage(Component.translatable("message.arcanespirits.craft_level",
                        spell.element().displayName(), required).withStyle(ChatFormatting.RED), true);
                return false;
            }
        }

        finishCraft(player, ModRegistry.scroll(spell), creative ? 0 : type.craftXpLevels());
        return true;
    }

    private boolean craftUpgrade(Player player) {
        if (!canCraftUpgrade(player)) return false;
        if (player.level().isClientSide) return true;
        finishCraft(player, ModRegistry.UPGRADE_SCROLL.get(), player.getAbilities().instabuild ? 0 : UPGRADE_XP_LEVELS);
        return true;
    }

    private void finishCraft(Player player, Item result, int xpLevels) {
        container.removeItem(PAPER, 1);
        container.removeItem(ESSENCE, 1);
        ItemStack out = container.getItem(OUTPUT);
        if (out.isEmpty()) {
            container.setItem(OUTPUT, new ItemStack(result));
        } else {
            out.grow(1);
            container.setChanged();
        }
        if (xpLevels > 0) player.giveExperienceLevels(-xpLevels);
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.BLOCKS, 1.0F, 1.0F));
        broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index <= OUTPUT) {
            if (!moveItemStackTo(stack, OUTPUT + 1, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.is(Items.PAPER)) {
            if (!moveItemStackTo(stack, PAPER, PAPER + 1, false)) return ItemStack.EMPTY;
        } else if (isIngredient(stack)) {
            if (!moveItemStackTo(stack, ESSENCE, ESSENCE + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModRegistry.MAGE_TABLE.get());
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, container));
    }
}
