package com.arcanespirits.world;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Bond Crystal logic: binding a tamed creature and calling it to the player from any dimension.
 * A creature in an unloaded chunk is found by loading its last known chunk for up to 10 seconds.
 */
public final class BondSummons {
    public static final String BONDED_TAG = "ArcaneSpiritsBonded";
    private static final String BOND = "Bond";
    private static final String BOND_NAME = "BondName";
    private static final int SEARCH_TICKS = 200;

    private static final class Pending {
        final UUID player;
        final UUID creature;
        final ResourceKey<Level> dimension;
        final ChunkPos chunk;
        int ticksLeft = SEARCH_TICKS;

        Pending(UUID player, UUID creature, ResourceKey<Level> dimension, ChunkPos chunk) {
            this.player = player;
            this.creature = creature;
            this.dimension = dimension;
            this.chunk = chunk;
        }
    }

    private static final List<Pending> PENDING = new ArrayList<>();

    /** Only tamed creatures owned by the player can be bound. */
    public static boolean canBind(Player player, Entity entity) {
        return entity instanceof LivingEntity && entity instanceof OwnableEntity ownable
                && player.getUUID().equals(ownable.getOwnerUUID());
    }

    @Nullable
    public static UUID boundId(ItemStack crystal) {
        CompoundTag tag = crystal.getTag();
        return tag != null && tag.hasUUID(BOND) ? tag.getUUID(BOND) : null;
    }

    @Nullable
    public static String boundName(ItemStack crystal) {
        CompoundTag tag = crystal.getTag();
        return tag != null && tag.contains(BOND_NAME) ? tag.getString(BOND_NAME) : null;
    }

    public static boolean bind(ServerPlayer player, ItemStack crystal, Entity creature) {
        if (!canBind(player, creature)) {
            player.displayClientMessage(Component.translatable("message.arcanespirits.bond.not_yours")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        CompoundTag tag = crystal.getOrCreateTag();
        tag.putUUID(BOND, creature.getUUID());
        tag.putString(BOND_NAME, creature.getName().getString());
        creature.getPersistentData().putBoolean(BONDED_TAG, true);
        BondData.get(player.server).update(creature);
        player.displayClientMessage(Component.translatable("message.arcanespirits.bond.bound", creature.getName())
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    public static void summon(ServerPlayer player, UUID id) {
        MinecraftServer server = player.server;
        Entity found = find(server, id);
        if (found != null) {
            bring(found, player);
            return;
        }
        for (Pending pending : PENDING) {
            if (pending.creature.equals(id)) return; // already being called
        }
        BondData.Entry entry = BondData.get(server).get(id);
        ServerLevel level = entry == null ? null : server.getLevel(entry.dimension());
        if (level == null) {
            lost(player);
            return;
        }
        ChunkPos chunk = new ChunkPos(entry.pos());
        level.setChunkForced(chunk.x, chunk.z, true);
        PENDING.add(new Pending(player.getUUID(), id, level.dimension(), chunk));
        player.displayClientMessage(Component.translatable("message.arcanespirits.bond.calling")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    @Nullable
    private static Entity find(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity != null && entity.isAlive()) return entity;
        }
        return null;
    }

    /** Server tick: finishes calls whose creature has been loaded, or gives up after the search time. */
    public static void tick(MinecraftServer server) {
        Iterator<Pending> iterator = PENDING.iterator();
        while (iterator.hasNext()) {
            Pending pending = iterator.next();
            ServerLevel level = server.getLevel(pending.dimension);
            Entity creature = level == null ? null : level.getEntity(pending.creature);
            ServerPlayer player = server.getPlayerList().getPlayer(pending.player);
            boolean found = creature != null && creature.isAlive();
            if (!found && player != null && --pending.ticksLeft > 0) continue;
            if (level != null) level.setChunkForced(pending.chunk.x, pending.chunk.z, false);
            iterator.remove();
            if (player == null) continue;
            if (found) bring(creature, player);
            else lost(player);
        }
    }

    /** Server stop: forced chunks are saved with the world, so never leave ours behind. */
    public static void releaseAll(MinecraftServer server) {
        for (Pending pending : PENDING) {
            ServerLevel level = server.getLevel(pending.dimension);
            if (level != null) level.setChunkForced(pending.chunk.x, pending.chunk.z, false);
        }
        PENDING.clear();
    }

    private static void bring(Entity creature, ServerPlayer player) {
        if (creature instanceof TamableAnimal tamable) {
            tamable.setOrderedToSit(false);
            tamable.setInSittingPose(false);
        }
        Vec3 pos = player.position();
        Entity moved = MagicTravel.teleport(creature, player.serverLevel(), pos);
        if (moved == null) {
            lost(player);
            return;
        }
        moved.getPersistentData().putBoolean(BONDED_TAG, true);
        BondData.get(player.server).update(moved);
        player.displayClientMessage(Component.translatable("message.arcanespirits.bond.arrived", moved.getName())
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static void lost(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.arcanespirits.bond.lost")
                .withStyle(ChatFormatting.RED), true);
    }

    private BondSummons() {}
}
