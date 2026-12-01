package com.arcanespirits.world;

import com.arcanespirits.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Moving players and creatures between the normal world and the magic island. */
public final class MagicTravel {
    private static final String RETURN = "ArcaneSpiritsReturn";

    /** Works within one dimension and across dimensions. Returns the moved entity (a new object after a dimension change). */
    @Nullable
    public static Entity teleport(Entity entity, ServerLevel dest, Vec3 pos) {
        entity.stopRiding();
        entity.ejectPassengers();
        Entity moved;
        if (entity.level() == dest) {
            entity.teleportTo(pos.x, pos.y, pos.z);
            moved = entity;
        } else {
            moved = entity.changeDimension(dest, new FixedTeleporter(pos));
        }
        if (moved != null) {
            moved.resetFallDistance();
            moved.setPortalCooldown();
            dest.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + 1.0, pos.z, 40, 0.4, 0.8, 0.4, 0.05);
            dest.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
        return moved;
    }

    private static CompoundTag persisted(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** Remembers where the player was before entering the magic world (kept through death). */
    public static void saveReturn(ServerPlayer player) {
        if (ModDimensions.isMagicWorld(player.level())) return;
        CompoundTag tag = new CompoundTag();
        tag.putString("Dim", player.level().dimension().location().toString());
        tag.putDouble("X", player.getX());
        tag.putDouble("Y", player.getY());
        tag.putDouble("Z", player.getZ());
        persisted(player).put(RETURN, tag);
    }

    /** Back to the remembered spot, or to the overworld spawn if there is none. */
    public static void sendHome(ServerPlayer player) {
        CompoundTag tag = persisted(player).getCompound(RETURN);
        ServerLevel dest = null;
        Vec3 pos = null;
        ResourceLocation dim = tag.contains("Dim") ? ResourceLocation.tryParse(tag.getString("Dim")) : null;
        if (dim != null) {
            dest = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
            pos = new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
        }
        if (dest == null || ModDimensions.isMagicWorld(dest)) {
            dest = player.server.overworld();
            pos = Vec3.atBottomCenterOf(topOf(dest, dest.getSharedSpawnPos()));
        }
        teleport(player, dest, pos);
    }

    @Nullable
    public static ServerLevel magicWorld(ServerPlayer player) {
        ServerLevel magic = player.server.getLevel(ModDimensions.MAGIC_WORLD);
        if (magic == null) {
            player.displayClientMessage(Component.translatable("message.arcanespirits.no_magic_world")
                    .withStyle(ChatFormatting.RED), true);
        }
        return magic;
    }

    /** Mystic compass: to the island, or home from it. */
    public static boolean compassTravel(ServerPlayer player) {
        if (ModDimensions.isMagicWorld(player.level())) {
            sendHome(player);
            return true;
        }
        ServerLevel magic = magicWorld(player);
        if (magic == null) return false;
        saveReturn(player);
        return teleport(player, magic, islandArrival(magic, player.getRandom())) != null;
    }

    /** A dry spot on the island surface, preferably a random one away from the center. */
    public static Vec3 islandArrival(ServerLevel level, RandomSource random) {
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = 15 + random.nextDouble() * 100;
            BlockPos top = surface(level, BlockPos.containing(Math.cos(angle) * radius, 0, Math.sin(angle) * radius));
            if (top != null) return Vec3.atBottomCenterOf(top);
        }
        return Vec3.atBottomCenterOf(islandCenter(level));
    }

    /** Surface at the island center; builds a small platform if world generation produced nothing there. */
    public static BlockPos islandCenter(ServerLevel level) {
        BlockPos top = surface(level, BlockPos.ZERO);
        if (top != null) return top;
        BlockPos platform = new BlockPos(0, 100, 0);
        BlockState bricks = ModRegistry.MYSTIC_BRICKS.get().defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) level.setBlockAndUpdate(platform.offset(dx, -1, dz), bricks);
        }
        return platform;
    }

    /** Heightmap top of a column, loading (and generating) its chunk first: unloaded chunks report the world bottom. */
    public static BlockPos topOf(Level level, BlockPos column) {
        level.getChunk(SectionPos.blockToSectionCoord(column.getX()), SectionPos.blockToSectionCoord(column.getZ()));
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }

    /** The first free block above solid, dry ground in this column, or null over the void or water. */
    @Nullable
    public static BlockPos surface(Level level, BlockPos column) {
        BlockPos top = topOf(level, column);
        if (top.getY() <= level.getMinBuildHeight() + 4) return null;
        if (!level.getBlockState(top.below()).getFluidState().isEmpty()) return null;
        return top;
    }

    private MagicTravel() {}
}
