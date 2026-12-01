package com.arcanespirits.event;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.AbstractSpiritEntity;
import com.arcanespirits.entity.DarkSpiritEntity;
import com.arcanespirits.entity.FireSpiritEntity;
import com.arcanespirits.entity.FrostSpiritEntity;
import com.arcanespirits.magic.PlayerMagic;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ArcaneSpirits.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModBusEvents {
    @SubscribeEvent
    public static void capabilities(RegisterCapabilitiesEvent event) {
        event.register(PlayerMagic.class);
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModRegistry.FIRE_SPIRIT.get(), AbstractSpiritEntity.createAttributes().build());
        event.put(ModRegistry.FROST_SPIRIT.get(), AbstractSpiritEntity.createAttributes().build());
        event.put(ModRegistry.DARK_SPIRIT.get(), AbstractSpiritEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void spawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(ModRegistry.FIRE_SPIRIT.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FireSpiritEntity::canSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModRegistry.FROST_SPIRIT.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FrostSpiritEntity::canSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModRegistry.DARK_SPIRIT.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, DarkSpiritEntity::canSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private ModBusEvents() {}
}
