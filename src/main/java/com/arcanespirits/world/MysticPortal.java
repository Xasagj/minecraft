package com.arcanespirits.world;

import com.arcanespirits.block.MysticPortalBlock;
import com.arcanespirits.magic.ModAdvancements;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * The mystic portal: a 4 wide, 5 tall frame of mystic bricks (corners included) with a 2x3 opening,
 * awakened with a Scroll of Awakening. Portals in the normal world lead to the center of the magic island;
 * the portal there leads every player back to where they came from.
 */
public final class MysticPortal {
    public static final int WIDTH = 4;
    public static final int HEIGHT = 5;
    /** Ticks a survival player must stand in the portal, like the nether portal. */
    public static final int PLAYER_WAIT = 60;
    private static final String TICKS = "ArcaneSpiritsPortalTicks";
    private static final String LAST = "ArcaneSpiritsPortalLast";

    /** origin = bottom corner with the lowest coordinate. along = horizontal offset, up = vertical offset. */
    public record Frame(BlockPos origin, Direction.Axis axis) {
        public BlockPos at(int along, int up) {
            return axis == Direction.Axis.X ? origin.offset(along, up, 0) : origin.offset(0, up, along);
        }

        public static boolean isBorder(int along, int up) {
            return along == 0 || along == WIDTH - 1 || up == 0 || up == HEIGHT - 1;
        }
    }

    public static boolean isFrameBlock(BlockState state) {
        return state.is(ModRegistry.MYSTIC_BRICKS.get());
    }

    /** A complete frame containing the given block, or null. */
    @Nullable
    public static Frame findFrame(Level level, BlockPos pos, boolean requireOpenInside) {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            for (int along = 0; along < WIDTH; along++) {
                for (int up = 0; up < HEIGHT; up++) {
                    BlockPos origin = axis == Direction.Axis.X ? pos.offset(-along, -up, 0) : pos.offset(0, -up, -along);
                    Frame frame = new Frame(origin, axis);
                    if (matches(level, frame, requireOpenInside)) return frame;
                }
            }
        }
        return null;
    }

    private static boolean matches(Level level, Frame frame, boolean requireOpenInside) {
        for (int along = 0; along < WIDTH; along++) {
            for (int up = 0; up < HEIGHT; up++) {
                BlockState state = level.getBlockState(frame.at(along, up));
                if (Frame.isBorder(along, up)) {
                    if (!isFrameBlock(state)) return false;
                } else if (requireOpenInside && !state.isAir() && !state.canBeReplaced()) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The awakening ritual. The scroll is used up only on success. */
    public static boolean tryActivate(ServerLevel level, BlockPos clicked, ServerPlayer player, ItemStack scroll) {
        Frame frame = findFrame(level, clicked, true);
        if (frame == null) {
            player.displayClientMessage(Component.translatable("message.arcanespirits.portal.incomplete")
                    .withStyle(ChatFormatting.RED), true);
            player.playNotifySound(SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5F, 1.2F);
            return false;
        }
        fill(level, frame);
        BlockPos center = frame.at(1, 2);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(frame.at(1, HEIGHT)));
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.playSound(null, center, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.8F, 1.4F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5,
                80, 0.8, 1.2, 0.8, 0.1);
        if (!player.getAbilities().instabuild) scroll.shrink(1);
        player.displayClientMessage(Component.translatable("message.arcanespirits.portal.awakened")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        ModAdvancements.grant(player, "magic_portal");
        return true;
    }

    private static void fill(Level level, Frame frame) {
        BlockState portal = ModRegistry.MYSTIC_PORTAL.get().defaultBlockState().setValue(MysticPortalBlock.AXIS, frame.axis());
        for (int along = 1; along < WIDTH - 1; along++) {
            for (int up = 1; up < HEIGHT - 1; up++) {
                level.setBlock(frame.at(along, up), portal, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Called every tick an entity touches a portal block. */
    public static void entityInside(ServerLevel level, Entity entity) {
        if (entity.isPassenger() || entity.isVehicle() || !entity.canChangeDimensions()) return;
        if (entity.isOnPortalCooldown()) {
            // Standing in the arrival portal keeps the cooldown: step out to use it again.
            entity.setPortalCooldown();
            return;
        }
        long now = level.getGameTime();
        CompoundTag data = entity.getPersistentData();
        long last = data.getLong(LAST);
        if (last == now) return; // touching two portal blocks at once
        int ticks = last == now - 1 ? data.getInt(TICKS) + 1 : 1;
        data.putLong(LAST, now);
        data.putInt(TICKS, ticks);
        int wait = entity instanceof Player player && !player.getAbilities().invulnerable ? PLAYER_WAIT : 1;
        if (ticks < wait) return;
        data.remove(TICKS);
        travel(level, entity);
    }

    private static void travel(ServerLevel from, Entity entity) {
        if (ModDimensions.isMagicWorld(from)) {
            if (entity instanceof ServerPlayer player) {
                MagicTravel.sendHome(player);
            } else {
                ServerLevel overworld = from.getServer().overworld();
                BlockPos spawn = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, overworld.getSharedSpawnPos());
                MagicTravel.teleport(entity, overworld, Vec3.atBottomCenterOf(spawn));
            }
            return;
        }
        ServerLevel magic = from.getServer().getLevel(ModDimensions.MAGIC_WORLD);
        if (magic == null) return;
        if (entity instanceof ServerPlayer player) MagicTravel.saveReturn(player);
        MagicTravel.teleport(entity, magic, islandPortalArrival(magic));
    }

    /** In front of the portal near the island center; the portal is built the first time. */
    public static Vec3 islandPortalArrival(ServerLevel level) {
        BlockPos center = MagicTravel.islandCenter(level);
        PoiManager poi = level.getPoiManager();
        poi.ensureLoadedAndValid(level, center, 64);
        Optional<BlockPos> found = poi.findClosest(holder -> holder.is(ModRegistry.MYSTIC_PORTAL_POI.getKey()),
                center, 64, PoiManager.Occupancy.ANY);
        BlockPos portal = found.orElseGet(() -> build(level, center).at(1, 1));
        return frontOf(level, portal);
    }

    /** Builds an active portal standing on the ground at the given position, with a small brick platform. */
    public static Frame build(ServerLevel level, BlockPos ground) {
        Frame frame = new Frame(ground.offset(-1, 0, 0), Direction.Axis.X);
        BlockState bricks = ModRegistry.MYSTIC_BRICKS.get().defaultBlockState();
        for (int along = -1; along <= WIDTH; along++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos column = frame.origin().offset(along, 0, dz);
                level.setBlockAndUpdate(column.below(), bricks);
                for (int up = 0; up <= HEIGHT; up++) level.setBlockAndUpdate(column.above(up), Blocks.AIR.defaultBlockState());
            }
        }
        for (int along = 0; along < WIDTH; along++) {
            for (int up = 0; up < HEIGHT; up++) {
                if (Frame.isBorder(along, up)) level.setBlockAndUpdate(frame.at(along, up), bricks);
            }
        }
        fill(level, frame);
        return frame;
    }

    private static Vec3 frontOf(Level level, BlockPos portal) {
        BlockPos bottom = portal;
        while (level.getBlockState(bottom.below()).is(ModRegistry.MYSTIC_PORTAL.get())) bottom = bottom.below();
        BlockState state = level.getBlockState(bottom);
        Direction.Axis axis = state.hasProperty(MysticPortalBlock.AXIS) ? state.getValue(MysticPortalBlock.AXIS) : Direction.Axis.X;
        Direction front = axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        for (Direction side : new Direction[]{front, front.getOpposite()}) {
            BlockPos spot = bottom.relative(side);
            if (level.getBlockState(spot).getCollisionShape(level, spot).isEmpty()
                    && level.getBlockState(spot.above()).getCollisionShape(level, spot.above()).isEmpty()
                    && !level.getBlockState(spot.below()).getCollisionShape(level, spot.below()).isEmpty()) {
                return Vec3.atBottomCenterOf(spot);
            }
        }
        return Vec3.atBottomCenterOf(bottom);
    }

    private MysticPortal() {}
}
