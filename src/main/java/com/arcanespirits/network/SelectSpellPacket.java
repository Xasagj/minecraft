package com.arcanespirits.network;

import com.arcanespirits.item.SpellBookItem;
import com.arcanespirits.magic.Spell;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SelectSpellPacket(InteractionHand hand, int spell) {

    public static void encode(SelectSpellPacket p, FriendlyByteBuf buf) {
        buf.writeEnum(p.hand);
        buf.writeVarInt(p.spell);
    }

    public static SelectSpellPacket decode(FriendlyByteBuf buf) {
        return new SelectSpellPacket(buf.readEnum(InteractionHand.class), buf.readVarInt());
    }

    public static void handle(SelectSpellPacket p, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null || p.spell < 0 || p.spell >= Spell.values().length) return;
            ItemStack stack = player.getItemInHand(p.hand);
            Spell spell = Spell.byIndex(p.spell);
            if (stack.getItem() instanceof SpellBookItem && SpellBookItem.isLearned(stack, spell)) {
                SpellBookItem.setSelected(stack, spell);
                player.displayClientMessage(
                        Component.translatable("message.arcanespirits.selected", spell.displayName()), true);
            }
        });
        context.get().setPacketHandled(true);
    }
}
