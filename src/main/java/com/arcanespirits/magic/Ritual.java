package com.arcanespirits.magic;

import com.arcanespirits.block.RitualAltarBlockEntity;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The upgrade ritual. Structure (altar in the middle):
 * <pre>
 *   level of the altar:   C C C      level below:  A A A
 *                         C X C                    A A A
 *                         C C C                    A A A
 * </pre>
 * C = chalk mark, X = ritual altar, A = block of amethyst.
 * Each elemental ingot on the altar plus one amethyst shard becomes one amethyst ingot of the same element.
 */
public final class Ritual {
    /** How far an upgrade scroll used in the air looks for an altar. */
    public static final int SEARCH_RADIUS = 6;

    @Nullable
    public static Item resultFor(ItemStack input) {
        if (input.isEmpty()) return null;
        for (Element element : Element.values()) {
            if (input.is(ModRegistry.elementIngot(element))) return ModRegistry.amethystIngot(element);
        }
        return null;
    }

    public static boolean isCatalyst(ItemStack stack) {
        return stack.is(Items.AMETHYST_SHARD);
    }

    /** What is missing around the altar; empty when the structure is complete. */
    public static List<Component> checkStructure(Level level, BlockPos altar) {
        List<Component> problems = new ArrayList<>();
        boolean platform = true;
        boolean chalk = true;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.getBlockState(altar.offset(dx, -1, dz)).is(Blocks.AMETHYST_BLOCK)) platform = false;
                if ((dx != 0 || dz != 0) && !level.getBlockState(altar.offset(dx, 0, dz)).is(ModRegistry.CHALK_MARK.get())) {
                    chalk = false;
                }
            }
        }
        if (!platform) problems.add(Component.translatable("message.arcanespirits.ritual.platform"));
        if (!chalk) problems.add(Component.translatable("message.arcanespirits.ritual.chalk"));
        return problems;
    }

    /** The nearest altar around the position, or null. */
    @Nullable
    public static BlockPos findAltar(Level level, BlockPos center) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-SEARCH_RADIUS, -3, -SEARCH_RADIUS),
                center.offset(SEARCH_RADIUS, 3, SEARCH_RADIUS))) {
            if (!level.getBlockState(pos).is(ModRegistry.RITUAL_ALTAR.get())) continue;
            double distance = pos.distSqr(center);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos.immutable();
            }
        }
        return best;
    }

    /** Runs the ritual. The scroll is used up only on success. */
    public static boolean perform(ServerLevel level, BlockPos altarPos, ServerPlayer player, ItemStack scroll) {
        if (!(level.getBlockEntity(altarPos) instanceof RitualAltarBlockEntity altar)) {
            return fail(player, Component.translatable("message.arcanespirits.ritual.no_altar"));
        }
        List<Component> problems = checkStructure(level, altarPos);
        Item result = resultFor(altar.ingot());
        if (result == null) problems.add(Component.translatable("message.arcanespirits.ritual.no_ingot"));
        if (!isCatalyst(altar.catalyst())) problems.add(Component.translatable("message.arcanespirits.ritual.no_amethyst"));
        if (!problems.isEmpty()) return fail(player, problems.get(0));

        int count = Math.min(altar.ingot().getCount(), altar.catalyst().getCount());
        altar.consume(count);
        if (!player.getAbilities().instabuild) scroll.shrink(1);

        playEffects(level, altarPos);
        Vec3 top = Vec3.atBottomCenterOf(altarPos).add(0.0, 1.0, 0.0);
        ItemStack sample = new ItemStack(result);
        int left = count;
        while (left > 0) {
            int size = Math.min(left, sample.getMaxStackSize());
            ItemEntity drop = new ItemEntity(level, top.x, top.y, top.z, new ItemStack(result, size));
            drop.setDeltaMovement(level.random.nextGaussian() * 0.05, 0.3, level.random.nextGaussian() * 0.05);
            drop.setDefaultPickUpDelay();
            level.addFreshEntity(drop);
            left -= size;
        }
        player.displayClientMessage(Component.translatable("message.arcanespirits.ritual.success",
                sample.getHoverName(), count).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        ModAdvancements.grant(player, "first_ritual");
        return true;
    }

    private static boolean fail(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.RED), true);
        player.playNotifySound(SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5F, 1.2F);
        return false;
    }

    private static void playEffects(ServerLevel level, BlockPos altar) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(altar.above()));
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.playSound(null, altar, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.3F);
        level.playSound(null, altar, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2.0F, 0.8F);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                level.sendParticles(ParticleTypes.END_ROD, altar.getX() + 0.5 + dx, altar.getY() + 0.2,
                        altar.getZ() + 0.5 + dz, 6, 0.2, 0.1, 0.2, 0.05);
            }
        }
        level.sendParticles(ParticleTypes.WITCH, altar.getX() + 0.5, altar.getY() + 1.2, altar.getZ() + 0.5,
                40, 0.4, 0.6, 0.4, 0.1);
    }

    private Ritual() {}
}
