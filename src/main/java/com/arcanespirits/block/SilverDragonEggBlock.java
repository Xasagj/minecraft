package com.arcanespirits.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Silver Dragon's egg. Same shape and behaviour as the vanilla dragon egg (falls, teleports when right-clicked),
 * but hitting it does not make it teleport, so it can simply be mined with a pickaxe.
 */
public class SilverDragonEggBlock extends DragonEggBlock {
    public SilverDragonEggBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        // No teleport: mining works normally.
    }
}
