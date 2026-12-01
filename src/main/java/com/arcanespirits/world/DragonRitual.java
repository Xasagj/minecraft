package com.arcanespirits.world;

import com.arcanespirits.entity.MiniDragonEntity;
import com.arcanespirits.entity.SilverDragonEntity;
import com.arcanespirits.magic.ModAdvancements;
import com.arcanespirits.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Summoning the Silver Dragon at the dragon altar: the player brings their own tamed little dragon within
 * 6 blocks of the altar and uses the altar twice within 5 seconds (the first time only warns).
 * The little dragon is sacrificed, the Silver Dragon wakes above the altar.
 */
public final class DragonRitual {
    public static final double PET_RANGE = 6.0;
    private static final String CONFIRM = "ArcaneSpiritsDragonConfirm";
    private static final int CONFIRM_TICKS = 100;

    @Nullable
    public static MiniDragonEntity findPet(ServerLevel level, BlockPos altar, ServerPlayer player) {
        return level.getEntitiesOfClass(MiniDragonEntity.class, new AABB(altar).inflate(PET_RANGE),
                        d -> d.isAlive() && d.isTame() && player.getUUID().equals(d.getOwnerUUID())).stream()
                .min(Comparator.comparingDouble(d -> d.distanceToSqr(Vec3.atCenterOf(altar))))
                .orElse(null);
    }

    public static boolean dragonAwake(ServerLevel level, BlockPos altar) {
        return !level.getEntitiesOfClass(SilverDragonEntity.class, new AABB(altar).inflate(160.0), SilverDragonEntity::isAlive).isEmpty();
    }

    /** Returns true when the Silver Dragon was summoned. */
    public static boolean trySummon(ServerLevel level, BlockPos altar, ServerPlayer player) {
        if (dragonAwake(level, altar)) {
            message(player, "message.arcanespirits.dragon_altar.awake", ChatFormatting.RED);
            return false;
        }
        MiniDragonEntity pet = findPet(level, altar, player);
        if (pet == null) {
            message(player, "message.arcanespirits.dragon_altar.no_pet", ChatFormatting.GRAY);
            return false;
        }
        CompoundTag data = player.getPersistentData();
        long now = level.getGameTime();
        if (now - data.getLong(CONFIRM) > CONFIRM_TICKS) {
            data.putLong(CONFIRM, now);
            player.displayClientMessage(Component.translatable("message.arcanespirits.dragon_altar.confirm", pet.getName())
                    .withStyle(ChatFormatting.GOLD), true);
            level.playSound(null, altar, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.0F, 0.6F);
            return false;
        }
        data.remove(CONFIRM);

        // The sacrifice.
        Vec3 at = pet.position();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(at);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.5, at.z, 60, 0.4, 0.6, 0.4, 0.08);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PARROT_DEATH, SoundSource.NEUTRAL, 1.0F, 0.7F);
        Component petName = pet.getName();
        BondData.get(level.getServer()).remove(pet.getUUID());
        pet.discard();

        SilverDragonEntity dragon = ModRegistry.SILVER_DRAGON.get().create(level);
        if (dragon == null) return false;
        dragon.setHome(altar);
        dragon.moveTo(altar.getX() + 0.5, altar.getY() + 8.0, altar.getZ() + 0.5, player.getYRot() + 180.0F, 0.0F);
        dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(altar), MobSpawnType.TRIGGERED, null, null);
        dragon.setPersistenceRequired();
        level.addFreshEntity(dragon);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, altar.getX() + 0.5, altar.getY() + 8.0, altar.getZ() + 0.5, 2, 1, 1, 1, 0);
        level.playSound(null, altar, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.8F);
        for (ServerPlayer nearby : level.getPlayers(p -> p.distanceToSqr(Vec3.atCenterOf(altar)) < 128 * 128)) {
            nearby.displayClientMessage(Component.translatable("message.arcanespirits.dragon_altar.summoned", petName)
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
        }
        ModAdvancements.grant(player, "dragon_sacrifice");
        return true;
    }

    private static void message(ServerPlayer player, String key, ChatFormatting color) {
        player.displayClientMessage(Component.translatable(key).withStyle(color), true);
    }

    private DragonRitual() {}
}
