package com.arcanespirits.network;

import com.arcanespirits.client.ClientMagic;
import com.arcanespirits.magic.Element;
import com.arcanespirits.magic.PlayerMagic;
import com.arcanespirits.magic.Spell;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncMagicPacket(int mana, int maxMana, int[] levels, int[] progress, int[] needed, int[] cooldowns) {

    public static SyncMagicPacket of(PlayerMagic m, long now) {
        int[] levels = new int[3];
        int[] progress = new int[3];
        int[] needed = new int[3];
        for (Element e : Element.values()) {
            levels[e.ordinal()] = m.level(e);
            progress[e.ordinal()] = m.progress(e);
            needed[e.ordinal()] = m.progressNeeded(e);
        }
        int[] cooldowns = new int[Spell.values().length];
        for (Spell s : Spell.values()) cooldowns[s.ordinal()] = m.cooldownLeft(s, now);
        return new SyncMagicPacket((int) m.mana(), m.maxMana(), levels, progress, needed, cooldowns);
    }

    public static void encode(SyncMagicPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.mana);
        buf.writeVarInt(p.maxMana);
        buf.writeVarIntArray(p.levels);
        buf.writeVarIntArray(p.progress);
        buf.writeVarIntArray(p.needed);
        buf.writeVarIntArray(p.cooldowns);
    }

    public static SyncMagicPacket decode(FriendlyByteBuf buf) {
        return new SyncMagicPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarIntArray(),
                buf.readVarIntArray(), buf.readVarIntArray(), buf.readVarIntArray());
    }

    public static void handle(SyncMagicPacket p, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMagic.accept(p)));
        context.get().setPacketHandled(true);
    }
}
