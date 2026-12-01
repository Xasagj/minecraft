package com.arcanespirits.world;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.WizardEntity;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * One wizard tower per world, on the Magic Island not far from its center (about 50 blocks east of the portal).
 * Built from the structure template wizard_tower the first time anyone enters the magic world, so it always
 * stands on land, never over the void.
 */
public final class WizardTower {
    public static final ResourceLocation TEMPLATE = ArcaneSpirits.id("wizard_tower");
    /** Preferred spot; the closest dry, solid place around it is used. */
    private static final BlockPos PREFERRED = new BlockPos(52, 0, 24);

    public static class Data extends SavedData {
        private static final String NAME = "arcanespirits_wizard_tower";
        @Nullable
        private BlockPos pos;

        public static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        @Nullable
        public BlockPos pos() { return pos; }

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            if (tag.contains("X")) data.pos = new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (pos != null) {
                tag.putInt("X", pos.getX());
                tag.putInt("Y", pos.getY());
                tag.putInt("Z", pos.getZ());
            }
            return tag;
        }
    }

    /** Where the tower's door is, or null if it has not been built yet. */
    @Nullable
    public static BlockPos location(ServerLevel magic) {
        return Data.get(magic).pos();
    }

    /** Builds the tower and its wizard if this world does not have them yet. Returns the tower position. */
    @Nullable
    public static BlockPos ensureBuilt(ServerLevel magic) {
        Data data = Data.get(magic);
        if (data.pos() != null) return data.pos();
        Optional<StructureTemplate> template = magic.getStructureManager().get(TEMPLATE);
        if (template.isEmpty()) return null;
        Vec3i size = template.get().getSize();
        BlockPos ground = findGround(magic);
        // The template's floor replaces the top ground block; its center column stands on the chosen spot.
        BlockPos origin = ground.offset(-size.getX() / 2, -1, -size.getZ() / 2);
        foundation(magic, origin, size);
        StructurePlaceSettings settings = new StructurePlaceSettings().setIgnoreEntities(true);
        template.get().placeInWorld(magic, origin, origin, settings, RandomSource.create(magic.getSeed()), Block.UPDATE_CLIENTS);

        WizardEntity wizard = ModRegistry.WIZARD.get().create(magic);
        if (wizard != null) {
            wizard.moveTo(origin.getX() + size.getX() / 2 + 0.5, origin.getY() + 1, origin.getZ() + size.getZ() / 2 + 0.5, 180.0F, 0.0F);
            wizard.finalizeSpawn(magic, magic.getCurrentDifficultyAt(wizard.blockPosition()), MobSpawnType.STRUCTURE, null, null);
            wizard.restrictTo(wizard.blockPosition(), 4);
            magic.addFreshEntity(wizard);
        }
        data.pos = ground;
        data.setDirty();
        return ground;
    }

    private static BlockPos findGround(ServerLevel magic) {
        for (int radius = 0; radius <= 48; radius += 8) {
            for (int dx = -radius; dx <= radius; dx += 8) {
                for (int dz = -radius; dz <= radius; dz += 8) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    BlockPos top = MagicTravel.surface(magic, PREFERRED.offset(dx, 0, dz));
                    if (top != null) return top;
                }
            }
        }
        return MagicTravel.islandCenter(magic).offset(12, 0, 0);
    }

    /** Fills the space under the tower floor down to the ground, so it never hangs over a slope. */
    private static void foundation(ServerLevel magic, BlockPos origin, Vec3i size) {
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        for (int x = 0; x < size.getX(); x++) {
            for (int z = 0; z < size.getZ(); z++) {
                for (int depth = 1; depth <= 16; depth++) {
                    BlockPos pos = origin.offset(x, -depth, z);
                    BlockState state = magic.getBlockState(pos);
                    if (!state.isAir() && !state.canBeReplaced()) break;
                    magic.setBlock(pos, stone, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private WizardTower() {}
}
