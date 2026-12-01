package com.arcanespirits.block;

import com.arcanespirits.item.DemonScrollItem;
import com.arcanespirits.item.UpgradeScrollItem;
import com.arcanespirits.magic.Ritual;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Found only in village and dungeon chests. RMB with an elemental ingot or an amethyst shard puts it on the altar,
 * RMB with an empty hand takes everything back, RMB with an upgrade scroll starts the ritual.
 */
public class RitualAltarBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2.0, 0.0, 2.0, 14.0, 3.0, 14.0),
            Block.box(4.0, 3.0, 4.0, 12.0, 10.0, 12.0),
            Block.box(1.0, 10.0, 1.0, 15.0, 13.0, 15.0));

    public RitualAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RitualAltarBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof UpgradeScrollItem || held.getItem() instanceof DemonScrollItem) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
                if (held.getItem() instanceof DemonScrollItem) Ritual.summonDemon(server, pos, serverPlayer, held);
                else Ritual.perform(server, pos, serverPlayer, held);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!(level.getBlockEntity(pos) instanceof RitualAltarBlockEntity altar)) return InteractionResult.PASS;

        if (!held.isEmpty()) {
            if (!Ritual.isCatalyst(held) && Ritual.resultFor(held) == null) return InteractionResult.PASS;
            if (!level.isClientSide && altar.insert(held)) {
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (altar.isEmpty()) {
                player.displayClientMessage(Component.translatable("message.arcanespirits.ritual.hint")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            } else {
                for (ItemStack stack : altar.takeAll()) {
                    if (!player.getInventory().add(stack)) player.drop(stack, false);
                }
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof RitualAltarBlockEntity altar) {
            for (ItemStack stack : altar.takeAll()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5 + (random.nextDouble() - 0.5),
                    pos.getY() + 1.3, pos.getZ() + 0.5 + (random.nextDouble() - 0.5), 0, -0.5, 0);
        }
    }
}
