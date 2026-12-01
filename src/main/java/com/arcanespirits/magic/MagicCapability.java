package com.arcanespirits.magic;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MagicCapability {
    public static final Capability<PlayerMagic> INSTANCE = CapabilityManager.get(new CapabilityToken<>() {});

    @Nullable
    public static PlayerMagic get(Player player) {
        return player.getCapability(INSTANCE).resolve().orElse(null);
    }

    public static class Provider implements ICapabilitySerializable<CompoundTag> {
        private final PlayerMagic data = new PlayerMagic();
        private final LazyOptional<PlayerMagic> optional = LazyOptional.of(() -> data);

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return INSTANCE.orEmpty(cap, optional);
        }

        @Override
        public CompoundTag serializeNBT() { return data.save(); }

        @Override
        public void deserializeNBT(CompoundTag nbt) { data.load(nbt); }
    }

    private MagicCapability() {}
}
