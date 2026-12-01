package com.arcanespirits.event;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.ModConfigs;
import com.arcanespirits.entity.AbstractMysticMob;
import com.arcanespirits.entity.AbstractSpiritEntity;
import com.arcanespirits.item.BondCrystalItem;
import com.arcanespirits.item.DragonCloakItem;
import com.arcanespirits.item.DragonEyeItem;
import com.arcanespirits.item.SpellBookItem;
import com.arcanespirits.magic.ArmorBonus;
import com.arcanespirits.magic.Element;
import com.arcanespirits.magic.MagicCapability;
import com.arcanespirits.magic.ModAdvancements;
import com.arcanespirits.magic.PlayerMagic;
import com.arcanespirits.magic.SpellCasting;
import com.arcanespirits.network.Network;
import com.arcanespirits.registry.ModRegistry;
import com.arcanespirits.world.BondData;
import com.arcanespirits.world.BondSummons;
import com.arcanespirits.world.MagicTravel;
import com.arcanespirits.world.ModDimensions;
import com.arcanespirits.world.DragonIsland;
import com.arcanespirits.world.WizardTower;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = ArcaneSpirits.MODID)
public final class GameEvents {
    private static final ResourceLocation DUNGEON_CHEST = new ResourceLocation("chests/simple_dungeon");
    private static final Set<ResourceLocation> VILLAGE_CHESTS = Set.of(
            new ResourceLocation("chests/village/village_temple"),
            new ResourceLocation("chests/village/village_cartographer"),
            new ResourceLocation("chests/village/village_plains_house"),
            new ResourceLocation("chests/village/village_desert_house"),
            new ResourceLocation("chests/village/village_savanna_house"),
            new ResourceLocation("chests/village/village_snowy_house"),
            new ResourceLocation("chests/village/village_taiga_house"));

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(ArcaneSpirits.id("magic"), new MagicCapability.Provider());
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        original.reviveCaps();
        PlayerMagic from = MagicCapability.get(original);
        PlayerMagic to = MagicCapability.get(event.getEntity());
        if (from != null && to != null) to.copyFrom(from, event.isWasDeath());
        original.invalidateCaps();
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) { sync(event.getEntity()); }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) { sync(event.getEntity()); }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.getEntity());
        // The wizard tower is built the first time anyone reaches the island.
        if (event.getTo() == ModDimensions.MAGIC_WORLD && event.getEntity() instanceof ServerPlayer player) {
            WizardTower.ensureBuilt(player.serverLevel());
            DragonIsland.ensureBuilt(player.serverLevel());
        }
    }

    private static void sync(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            PlayerMagic magic = MagicCapability.get(player);
            if (magic != null) Network.sync(serverPlayer, magic);
        }
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !player.isAlive()) return;
        // Falling off the edge of the magic island brings you home instead of into the void.
        if (player.getY() < ModDimensions.FALL_OUT_Y && ModDimensions.isMagicWorld(player.level())) {
            MagicTravel.sendHome(player);
            player.displayClientMessage(Component.translatable("message.arcanespirits.fell_off")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return;
        }
        DragonCloakItem.updateFlight(player);
        PlayerMagic magic = MagicCapability.get(player);
        if (magic == null) return;
        long now = player.level().getGameTime();

        if (magic.shield() != null) {
            boolean broken = player.getAbsorptionAmount() <= magic.shieldBaseline() + 0.001F;
            if (broken || now >= magic.shieldEnd()) {
                SpellCasting.removeShield(player, magic);
            } else if (player.tickCount % 5 == 0) {
                player.serverLevel().sendParticles(magic.shield().particle(), player.getX(), player.getY() + 1.0,
                        player.getZ(), 2, 0.5, 0.7, 0.5, 0.0);
            }
        }

        if (player.tickCount % 20 == 0) {
            int regen = magic.inCombat(now) ? ModConfigs.REGEN_IN_COMBAT.get() : ModConfigs.REGEN_OUT_OF_COMBAT.get();
            magic.setMana(magic.mana() + (float) (regen * ModConfigs.MANA_REGEN_MULTIPLIER.get()
                    * ArmorBonus.regenMultiplier(player) * DragonEyeItem.regenMultiplier(player)));
            Network.sync(player, magic);
            applySetEffects(player);
        }
    }

    /** Passive effects of a full armor set. Slowness and wither immunity are handled in effectApplicable. */
    private static void applySetEffects(ServerPlayer player) {
        Element set = ArmorBonus.fullSet(player);
        if (set == Element.FIRE && player.isOnFire()) {
            player.clearFire();
        } else if (set == Element.DARK) {
            MobEffectInstance vision = player.getEffect(MobEffects.NIGHT_VISION);
            // Refreshed early: night vision flickers during its last 10 seconds.
            if (vision == null || vision.getDuration() < 240) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, true));
            }
        }
    }

    /** Bond Crystal on a creature: bind it. Runs before the creature's own interaction (sitting, riding...). */
    @SubscribeEvent
    public static void interactEntity(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getItemStack().getItem() instanceof BondCrystalItem)) return;
        if (!BondSummons.canBind(event.getEntity(), event.getTarget())) return;
        if (event.getEntity() instanceof ServerPlayer player) BondSummons.bind(player, event.getItemStack(), event.getTarget());
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** Keeps the last known place of bound creatures up to date. */
    @SubscribeEvent
    public static void livingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.tickCount % 100 != 0 || entity.level().isClientSide
                || !entity.getPersistentData().getBoolean(BondSummons.BONDED_TAG)) return;
        BondData.get(entity.getServer()).update(entity);
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && entity.getPersistentData().getBoolean(BondSummons.BONDED_TAG)) {
            BondData.get(entity.getServer()).remove(entity.getUUID());
        }
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) BondSummons.tick(event.getServer());
    }

    @SubscribeEvent
    public static void serverStopping(ServerStoppingEvent event) {
        BondSummons.releaseAll(event.getServer());
    }

    /** Full fire set: fire and lava do not hurt. */
    @SubscribeEvent
    public static void attacked(LivingAttackEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && ArmorBonus.fullSet(event.getEntity()) == Element.FIRE) {
            event.setCanceled(true);
        }
    }

    /** Full frost set: no slowness. Full dark set: no wither. */
    @SubscribeEvent
    public static void effectApplicable(MobEffectEvent.Applicable event) {
        MobEffect effect = event.getEffectInstance().getEffect();
        if (effect != MobEffects.MOVEMENT_SLOWDOWN && effect != MobEffects.WITHER) return;
        Element set = ArmorBonus.fullSet(event.getEntity());
        if ((set == Element.FROST && effect == MobEffects.MOVEMENT_SLOWDOWN)
                || (set == Element.DARK && effect == MobEffects.WITHER)) {
            event.setResult(Event.Result.DENY);
        }
    }

    /** The Ritual Altar can not be crafted: it is found in dungeon and village chests. */
    @SubscribeEvent
    public static void lootTables(LootTableLoadEvent event) {
        double chance;
        if (event.getName().equals(DUNGEON_CHEST)) {
            chance = ModConfigs.ALTAR_DUNGEON_CHANCE.get();
        } else if (VILLAGE_CHESTS.contains(event.getName())) {
            chance = ModConfigs.ALTAR_VILLAGE_CHANCE.get();
        } else {
            return;
        }
        if (chance <= 0) return;
        event.getTable().addPool(LootPool.lootPool()
                .name(ArcaneSpirits.MODID + ":ritual_altar")
                .setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance((float) chance))
                .add(LootItem.lootTableItem(ModRegistry.RITUAL_ALTAR_ITEM.get()))
                .build());
    }

    /** Element progress: every picked up orb counts while the book is held. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void pickupXp(PlayerXpEvent.PickupXp event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.getMainHandItem().getItem() instanceof SpellBookItem)
                && !(player.getOffhandItem().getItem() instanceof SpellBookItem)) return;
        DragonCloakItem.updateFlight(player);
        PlayerMagic magic = MagicCapability.get(player);
        if (magic == null) return;
        Element element = magic.active();
        if (magic.addOrb()) {
            player.sendSystemMessage(Component.translatable("message.arcanespirits.level_up",
                    element.displayName(), magic.level(element)).withStyle(ChatFormatting.GREEN));
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.3F);
            ModAdvancements.checkLevels(player, magic);
        }
        Network.sync(player, magic);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || event.getAmount() <= 0) return;
        long now = victim.level().getGameTime();
        Entity attacker = event.getSource().getEntity();

        if (attacker instanceof ServerPlayer player && player != victim) {
            PlayerMagic magic = MagicCapability.get(player);
            if (magic != null) magic.markCombat(now);
        }
        // A full amethyst set strikes back at melee attackers with its element.
        if (attacker instanceof LivingEntity living && living != victim
                && event.getSource().getDirectEntity() == living && ArmorBonus.upgradedSet(victim)) {
            Element set = ArmorBonus.fullSet(victim);
            if (set == Element.FIRE) {
                living.setSecondsOnFire(4);
            } else if (set == Element.FROST) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), victim);
            } else if (set == Element.DARK) {
                living.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0), victim);
            }
        }
        if (!(victim instanceof ServerPlayer player)) return;
        DragonCloakItem.updateFlight(player);
        PlayerMagic magic = MagicCapability.get(player);
        if (magic == null) return;
        if (attacker != null) magic.markCombat(now);

        Element shield = magic.shield();
        if (shield == null || player.getAbsorptionAmount() <= magic.shieldBaseline()) return;
        if (!(attacker instanceof LivingEntity living) || living == player) return;
        boolean empowered = magic.shieldLevel() >= 5 && ModConfigs.EMPOWERED_SPELLS.get();
        if (shield == Element.FIRE && event.getSource().getDirectEntity() == living) {
            living.setSecondsOnFire(empowered ? 6 : 4);
        } else if (shield == Element.DARK) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false, true));
        }
    }

    @SubscribeEvent
    public static void knockBack(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerMagic magic = MagicCapability.get(player);
            if (magic != null && magic.shield() == Element.FROST
                    && player.getAbsorptionAmount() > magic.shieldBaseline()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.level().isClientSide) return;
        if (mob instanceof AbstractSpiritEntity spirit) {
            scaleEssence(event, ModRegistry.essence(spirit.element()));
            return;
        }
        if (mob instanceof AbstractMysticMob mystic) {
            int base = mystic.essenceDrops(mob.getRandom()) + event.getLootingLevel();
            addEssence(event, ModRegistry.essence(mystic.element()), base * ModConfigs.DROP_MULTIPLIER.get());
            return;
        }
        Element bonus = mob.getType() == EntityType.BLAZE ? Element.FIRE
                : mob.getType() == EntityType.STRAY ? Element.FROST
                : mob.getType() == EntityType.WITHER_SKELETON ? Element.DARK : null;
        if (bonus == null || !(event.getSource().getEntity() instanceof Player)) return;
        double chance = ModConfigs.BONUS_ESSENCE_CHANCE.get() * ModConfigs.DROP_MULTIPLIER.get();
        if (mob.getRandom().nextDouble() < chance) {
            event.getDrops().add(drop(mob, new ItemStack(ModRegistry.essence(bonus))));
        }
    }

    /** Applies the config drop multiplier on top of the loot table result. */
    private static void scaleEssence(LivingDropsEvent event, Item essence) {
        double multiplier = ModConfigs.DROP_MULTIPLIER.get();
        if (multiplier == 1.0) return;
        int total = 0;
        List<ItemEntity> old = new ArrayList<>();
        for (ItemEntity entity : event.getDrops()) {
            if (entity.getItem().is(essence)) {
                total += entity.getItem().getCount();
                old.add(entity);
            }
        }
        event.getDrops().removeAll(old);
        addEssence(event, essence, total * multiplier);
    }

    /** Adds a fractional amount of essence: 2.5 means 2 plus 50% chance of a third. */
    private static void addEssence(LivingDropsEvent event, Item essence, double amount) {
        int count = (int) amount;
        if (event.getEntity().getRandom().nextDouble() < amount - count) count++;
        while (count > 0) {
            int size = Math.min(64, count);
            event.getDrops().add(drop(event.getEntity(), new ItemStack(essence, size)));
            count -= size;
        }
    }

    private static ItemEntity drop(LivingEntity mob, ItemStack stack) {
        return new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), stack);
    }

    /** Operator commands: /arcanespirits level <element> <1-10>, /arcanespirits mana */
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> level = Commands.literal("level");
        for (Element element : Element.values()) {
            level.then(Commands.literal(element.id())
                    .then(Commands.argument("value", IntegerArgumentType.integer(1, PlayerMagic.MAX_LEVEL))
                            .executes(context -> {
                                ServerPlayer player = context.getSource().getPlayerOrException();
                                PlayerMagic magic = MagicCapability.get(player);
                                if (magic == null) return 0;
                                magic.setLevel(element, IntegerArgumentType.getInteger(context, "value"));
                                ModAdvancements.checkLevels(player, magic);
                                Network.sync(player, magic);
                                return 1;
                            })));
        }
        event.getDispatcher().register(Commands.literal("arcanespirits")
                .requires(source -> source.hasPermission(2))
                .then(level)
                .then(Commands.literal("mana").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    PlayerMagic magic = MagicCapability.get(player);
                    if (magic == null) return 0;
                    magic.setMana(magic.maxMana());
                    Network.sync(player, magic);
                    return 1;
                }))
                // Same as the mystic compass: to the island, or back home.
                .then(Commands.literal("island").executes(context ->
                        MagicTravel.compassTravel(context.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("dragon_island").executes(context -> {
                    var magic = context.getSource().getServer().getLevel(ModDimensions.MAGIC_WORLD);
                    var pos = magic == null ? null : DragonIsland.ensureBuilt(magic);
                    if (pos == null) return 0;
                    context.getSource().sendSuccess(() -> Component.translatable("message.arcanespirits.dragon_island_at",
                            pos.getX(), pos.getY(), pos.getZ()), false);
                    return 1;
                }))
                .then(Commands.literal("tower").executes(context -> {
                    var server = context.getSource().getServer();
                    var magic = server.getLevel(ModDimensions.MAGIC_WORLD);
                    var pos = magic == null ? null : WizardTower.ensureBuilt(magic);
                    if (pos == null) return 0;
                    context.getSource().sendSuccess(() -> Component.translatable("message.arcanespirits.tower_at",
                            pos.getX(), pos.getY(), pos.getZ()), false);
                    return 1;
                })));
    }

    private GameEvents() {}
}
