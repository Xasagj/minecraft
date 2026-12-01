package com.arcanespirits.world;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * The dragon islet: a small floating island north of the Magic Island with the dragon altar in its middle,
 * joined to the big island by a half-ruined bridge (1 block gaps to jump over). Built once per world, from the
 * structure template dragon_islet, the first time anyone enters the magic world.
 */
public final class DragonIsland {
    public static final ResourceLocation TEMPLATE = ArcaneSpirits.id("dragon_islet");
    /** Template size and the height of its grass surface inside the template (see tools/gen_data4.py). */
    public static final int SIZE = 29;
    public static final int TOP = 16;
    /** Void between the edge of the Magic Island and the islet. */
    public static final int GAP = 34;

    public static class Data extends SavedData {
        private static final String NAME = "arcanespirits_dragon_island";
        @Nullable
        private BlockPos altar;

        public static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            if (tag.contains("Altar")) data.altar = NbtUtils.readBlockPos(tag.getCompound("Altar"));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (altar != null) tag.put("Altar", NbtUtils.writeBlockPos(altar));
            return tag;
        }
    }

    /** Position of the dragon altar, or null if the islet has not been built yet. */
    @Nullable
    public static BlockPos altar(ServerLevel magic) {
        return Data.get(magic).altar;
    }

    /** Builds the islet and its bridge if this world does not have them yet. Returns the altar position. */
    @Nullable
    public static BlockPos ensureBuilt(ServerLevel magic) {
        Data data = Data.get(magic);
        if (data.altar != null) return data.altar;
        Optional<StructureTemplate> template = magic.getStructureManager().get(TEMPLATE);
        if (template.isEmpty()) return null;

        // The northern edge of the island along x = 0: the farthest land in that direction.
        BlockPos edge = null;
        for (int z = -40; z >= -260; z -= 2) {
            BlockPos top = MagicTravel.surface(magic, new BlockPos(0, 0, z));
            if (top != null) edge = top;
        }
        if (edge == null) edge = MagicTravel.islandCenter(magic);
        int groundY = edge.getY() - 1;
        BlockPos center = new BlockPos(0, groundY, edge.getZ() - GAP - SIZE / 2);
        BlockPos origin = center.offset(-SIZE / 2, -TOP, -SIZE / 2);
        StructurePlaceSettings settings = new StructurePlaceSettings().setIgnoreEntities(true);
        template.get().placeInWorld(magic, origin, origin, settings, RandomSource.create(magic.getSeed() ^ 0x51L), Block.UPDATE_CLIENTS);
        bridge(magic, edge.getZ() + 3, center.getZ() + SIZE / 2 - 1, groundY);

        BlockPos altar = center.above();
        if (!magic.getBlockState(altar).is(ModRegistry.DRAGON_ALTAR.get())) {
            magic.setBlockAndUpdate(altar, ModRegistry.DRAGON_ALTAR.get().defaultBlockState());
        }
        data.altar = altar;
        data.setDirty();
        return altar;
    }

    /** Three blocks wide, from the island (fromZ) north to the islet (toZ), with a jumpable gap every 9 blocks. */
    private static void bridge(ServerLevel magic, int fromZ, int toZ, int y) {
        RandomSource random = RandomSource.create(magic.getSeed() ^ 0xB12DL);
        BlockState bricks = ModRegistry.MYSTIC_BRICKS.get().defaultBlockState();
        BlockState cracked = ModRegistry.CRACKED_MYSTIC_BRICKS.get().defaultBlockState();
        int step = 0;
        for (int z = fromZ; z >= toZ; z--, step++) {
            boolean gap = step > 6 && step % 9 == 0 && z > toZ + 3;
            for (int x = -1; x <= 1; x++) {
                BlockPos pos = new BlockPos(x, y, z);
                for (int up = 1; up <= 3; up++) magic.setBlock(pos.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                BlockState floor = gap ? Blocks.AIR.defaultBlockState() : random.nextInt(4) == 0 ? cracked : bricks;
                magic.setBlock(pos, floor, Block.UPDATE_CLIENTS);
            }
        }
    }

    private DragonIsland() {}
}
