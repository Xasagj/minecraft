package com.arcanespirits.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Temporary ice: turns back into water or air. Scheduled ticks survive a world reload. */
public class ArcaneIceBlock extends Block {
    public static final BooleanProperty WATER = BooleanProperty.create("water");

    public ArcaneIceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATER);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlockAndUpdate(pos, state.getValue(WATER) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
    }
}
