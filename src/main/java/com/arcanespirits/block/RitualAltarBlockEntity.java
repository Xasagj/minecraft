package com.arcanespirits.block;

import com.arcanespirits.magic.Ritual;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Holds the ritual ingredients: a stack of elemental ingots and a stack of amethyst shards. */
public class RitualAltarBlockEntity extends BlockEntity {
    private ItemStack ingot = ItemStack.EMPTY;
    private ItemStack catalyst = ItemStack.EMPTY;

    public RitualAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.RITUAL_ALTAR_ENTITY.get(), pos, state);
    }

    public ItemStack ingot() { return ingot; }
    public ItemStack catalyst() { return catalyst; }

    public boolean isEmpty() { return ingot.isEmpty() && catalyst.isEmpty(); }

    /** Moves as much of the held stack as fits into its slot. Returns true if anything moved. */
    public boolean insert(ItemStack held) {
        boolean isCatalyst = Ritual.isCatalyst(held);
        if (!isCatalyst && Ritual.resultFor(held) == null) return false;
        ItemStack slot = isCatalyst ? catalyst : ingot;
        if (!slot.isEmpty() && !ItemStack.isSameItemSameTags(slot, held)) return false;
        int move = Math.min(held.getCount(), held.getMaxStackSize() - slot.getCount());
        if (move <= 0) return false;
        if (slot.isEmpty()) {
            ItemStack copy = held.copy();
            copy.setCount(move);
            if (isCatalyst) catalyst = copy;
            else ingot = copy;
        } else {
            slot.grow(move);
        }
        held.shrink(move);
        changed();
        return true;
    }

    /** Empties the altar, catalyst first. */
    public List<ItemStack> takeAll() {
        List<ItemStack> result = new ArrayList<>();
        if (!catalyst.isEmpty()) result.add(catalyst);
        if (!ingot.isEmpty()) result.add(ingot);
        catalyst = ItemStack.EMPTY;
        ingot = ItemStack.EMPTY;
        changed();
        return result;
    }

    /** Uses up one ingot and one shard per converted ingot. */
    public void consume(int count) {
        ingot.shrink(count);
        catalyst.shrink(count);
        if (ingot.isEmpty()) ingot = ItemStack.EMPTY;
        if (catalyst.isEmpty()) catalyst = ItemStack.EMPTY;
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ingot = ItemStack.of(tag.getCompound("Ingot"));
        catalyst = ItemStack.of(tag.getCompound("Catalyst"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        // Always written, even when empty: an empty update tag is dropped by the packet,
        // and the client would keep drawing items that are already gone.
        tag.put("Ingot", ingot.save(new CompoundTag()));
        tag.put("Catalyst", catalyst.save(new CompoundTag()));
    }

    /** The client draws the items on top of the altar. */
    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
