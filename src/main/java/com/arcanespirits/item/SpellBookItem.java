package com.arcanespirits.item;

import com.arcanespirits.magic.Spell;
import com.arcanespirits.magic.SpellCasting;
import com.arcanespirits.menu.SpellBookMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** RMB casts the selected spell, Shift+RMB opens the book, holding R opens the radial menu. */
public class SpellBookItem extends Item {
    private static final String LEARNED = "Learned";
    private static final String SELECTED = "Selected";

    public SpellBookItem(Properties properties) {
        super(properties);
    }

    public static int learnedMask(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(LEARNED);
    }

    public static boolean isLearned(ItemStack stack, Spell spell) {
        return (learnedMask(stack) & (1 << spell.ordinal())) != 0;
    }

    public static void learn(ItemStack stack, Spell spell) {
        stack.getOrCreateTag().putInt(LEARNED, learnedMask(stack) | (1 << spell.ordinal()));
        if (getSelected(stack) == null) setSelected(stack, spell);
    }

    @Nullable
    public static Spell getSelected(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(SELECTED)) return null;
        Spell spell = Spell.byIndex(tag.getInt(SELECTED));
        return isLearned(stack, spell) ? spell : null;
    }

    public static void setSelected(ItemStack stack, Spell spell) {
        stack.getOrCreateTag().putInt(SELECTED, spell.ordinal());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                open(serverPlayer, hand);
            } else {
                Spell selected = getSelected(stack);
                if (selected == null) {
                    player.displayClientMessage(Component.translatable("message.arcanespirits.no_spell")
                            .withStyle(ChatFormatting.YELLOW), true);
                } else {
                    SpellCasting.cast(serverPlayer, selected);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void open(ServerPlayer player, InteractionHand hand) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inventory, p) -> new SpellBookMenu(id, inventory, hand),
                Component.translatable("item.arcanespirits.spell_book")),
                buf -> buf.writeEnum(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.arcanespirits.book.learned",
                Integer.bitCount(learnedMask(stack)), Spell.values().length).withStyle(ChatFormatting.GRAY));
        Spell selected = getSelected(stack);
        if (selected != null) {
            tooltip.add(Component.translatable("tooltip.arcanespirits.book.selected", selected.displayName())
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.arcanespirits.book.controls").withStyle(ChatFormatting.DARK_GRAY));
    }
}
