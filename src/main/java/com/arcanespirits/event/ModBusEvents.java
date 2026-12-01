package com.arcanespirits.event;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.AbstractSpiritEntity;
import com.arcanespirits.entity.DarkSpiritEntity;
import com.arcanespirits.entity.DemonEntity;
import com.arcanespirits.entity.FairyEntity;
import com.arcanespirits.entity.FireSpiritEntity;
import com.arcanespirits.entity.FrostSpiritEntity;
import com.arcanespirits.entity.GhostEntity;
import com.arcanespirits.entity.MagicBatEntity;
import com.arcanespirits.entity.MiniDragonEntity;
import com.arcanespirits.entity.SilverDragonEntity;
import com.arcanespirits.entity.UnicornEntity;
import com.arcanespirits.entity.WizardEntity;
import com.arcanespirits.entity.MysticArcherEntity;
import com.arcanespirits.entity.MysticMageEntity;
import com.arcanespirits.entity.WarlockEntity;
import com.arcanespirits.magic.PlayerMagic;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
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
        event.put(ModRegistry.MYSTIC_ARCHER.get(), MysticArcherEntity.createAttributes().build());
        event.put(ModRegistry.MYSTIC_MAGE.get(), MysticMageEntity.createAttributes().build());
        event.put(ModRegistry.WARLOCK.get(), WarlockEntity.createAttributes().build());
        event.put(ModRegistry.GHOST.get(), GhostEntity.createAttributes().build());
        event.put(ModRegistry.FAIRY.get(), FairyEntity.createAttributes().build());
        event.put(ModRegistry.MAGIC_BAT.get(), MagicBatEntity.createAttributes().build());
        event.put(ModRegistry.UNICORN.get(), UnicornEntity.createAttributes().build());
        event.put(ModRegistry.MINI_DRAGON.get(), MiniDragonEntity.createAttributes().build());
        event.put(ModRegistry.DEMON.get(), DemonEntity.createAttributes().build());
        event.put(ModRegistry.SILVER_DRAGON.get(), SilverDragonEntity.createAttributes().build());
        event.put(ModRegistry.WIZARD.get(), WizardEntity.createAttributes().build());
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
        // The mystic mobs follow the usual monster rules: darkness, solid ground, not in peaceful.
        event.register(ModRegistry.MYSTIC_ARCHER.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModRegistry.MYSTIC_MAGE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModRegistry.WARLOCK.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModRegistry.GHOST.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        // Creatures of the magic island: on grass in daylight, like vanilla animals.
        event.register(ModRegistry.FAIRY.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModRegistry.MAGIC_BAT.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModRegistry.UNICORN.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModRegistry.MINI_DRAGON.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private ModBusEvents() {}
}
