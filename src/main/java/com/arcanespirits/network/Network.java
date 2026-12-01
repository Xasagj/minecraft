package com.arcanespirits.network;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.magic.PlayerMagic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class Network {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ArcaneSpirits.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.registerMessage(0, SyncMagicPacket.class, SyncMagicPacket::encode, SyncMagicPacket::decode,
                SyncMagicPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, SelectSpellPacket.class, SelectSpellPacket::encode, SelectSpellPacket::decode,
                SelectSpellPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sync(ServerPlayer player, PlayerMagic magic) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), SyncMagicPacket.of(magic, player.level().getGameTime()));
    }

    private Network() {}
}
