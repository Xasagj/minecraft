package com.arcanespirits.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Last known place of every creature bound to a Bond Crystal, so it can be found even in an unloaded chunk. */
public class BondData extends SavedData {
    private static final String NAME = "arcanespirits_bonds";

    public record Entry(ResourceKey<Level> dimension, BlockPos pos) {}

    private final Map<UUID, Entry> entries = new HashMap<>();

    public static BondData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(BondData::load, BondData::new, NAME);
    }

    @Nullable
    public Entry get(UUID id) { return entries.get(id); }

    public void update(Entity entity) {
        Entry entry = new Entry(entity.level().dimension(), entity.blockPosition());
        if (!entry.equals(entries.put(entity.getUUID(), entry))) setDirty();
    }

    public void remove(UUID id) {
        if (entries.remove(id) != null) setDirty();
    }

    public static BondData load(CompoundTag tag) {
        BondData data = new BondData();
        for (Tag element : tag.getList("Bonds", Tag.TAG_COMPOUND)) {
            CompoundTag bond = (CompoundTag) element;
            ResourceLocation dim = ResourceLocation.tryParse(bond.getString("Dim"));
            if (dim == null || !bond.hasUUID("Id")) continue;
            data.entries.put(bond.getUUID("Id"), new Entry(ResourceKey.create(Registries.DIMENSION, dim),
                    new BlockPos(bond.getInt("X"), bond.getInt("Y"), bond.getInt("Z"))));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        entries.forEach((id, entry) -> {
            CompoundTag bond = new CompoundTag();
            bond.putUUID("Id", id);
            bond.putString("Dim", entry.dimension().location().toString());
            bond.putInt("X", entry.pos().getX());
            bond.putInt("Y", entry.pos().getY());
            bond.putInt("Z", entry.pos().getZ());
            list.add(bond);
        });
        tag.put("Bonds", list);
        return tag;
    }
}
