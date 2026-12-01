package com.arcanespirits.gametest;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.block.RitualAltarBlockEntity;
import com.arcanespirits.entity.AbstractMysticMob;
import com.arcanespirits.entity.DemonEntity;
import com.arcanespirits.entity.SilverDragonEntity;
import com.arcanespirits.entity.WizardEntity;
import com.arcanespirits.entity.FairyEntity;
import com.arcanespirits.entity.MiniDragonEntity;
import com.arcanespirits.entity.SpellBoltEntity;
import com.arcanespirits.entity.SpellZoneEntity;
import com.arcanespirits.item.ArmorTier;
import com.arcanespirits.item.DragonCloakItem;
import com.arcanespirits.item.DragonEyeItem;
import com.arcanespirits.item.MagicArmorItem;
import com.arcanespirits.item.SpellBookItem;
import com.arcanespirits.magic.ArmorBonus;
import com.arcanespirits.magic.FireBeam;
import com.arcanespirits.magic.Element;
import com.arcanespirits.magic.MagicCapability;
import com.arcanespirits.magic.PlayerMagic;
import com.arcanespirits.magic.Ritual;
import com.arcanespirits.magic.Spell;
import com.arcanespirits.magic.SpellCasting;
import com.arcanespirits.magic.SpellType;
import com.arcanespirits.menu.MageTableMenu;
import com.arcanespirits.menu.SpellBookMenu;
import com.arcanespirits.registry.ModRegistry;
import com.arcanespirits.world.BondSummons;
import com.arcanespirits.world.MagicTravel;
import com.arcanespirits.world.ModDimensions;
import com.arcanespirits.world.MysticPortal;
import com.arcanespirits.world.DragonIsland;
import com.arcanespirits.world.DragonRitual;
import com.arcanespirits.world.WizardTower;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.UUID;

@GameTestHolder(ArcaneSpirits.MODID)
@PrefixGameTestTemplate(false)
public class ModGameTests {

    private static ServerPlayer player(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        Vec3 pos = helper.absoluteVec(new Vec3(4.5, 1.0, 1.5));
        player.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        player.getInventory().clearContent();
        player.getAbilities().instabuild = false;
        return player;
    }

    @GameTest(template = "floor")
    public static void dataIsLoaded(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        for (String recipe : new String[]{"spell_book", "mage_table", "chalk", "mystic_ingot_from_smelting",
                "mystic_ingot_from_blasting", "fire_ingot", "frost_mystic_helmet", "dark_amethyst_boots_smithing",
                "mystic_bricks", "awakening_scroll", "mystic_compass", "bond_crystal", "demon_scroll"}) {
            helper.assertTrue(server.getRecipeManager().byKey(ArcaneSpirits.id(recipe)).isPresent(), "recipe " + recipe);
        }
        for (String advancement : new String[]{"root", "first_cast", "element_master", "all_elements",
                "mystic_ingot", "first_ritual", "amethyst_armor", "magic_portal", "magic_world", "tame_dragon", "mystic_compass", "summon_demon", "slay_demon", "wizard_trade",
                "dragon_sacrifice", "slay_silver_dragon", "dragon_cloak"}) {
            helper.assertTrue(server.getAdvancements().getAdvancement(ArcaneSpirits.id(advancement)) != null,
                    "advancement " + advancement);
        }
        for (String table : new String[]{"entities/fire_spirit", "entities/frost_spirit", "entities/dark_spirit", "blocks/mage_table",
                "blocks/mystic_ore", "blocks/deepslate_mystic_ore", "blocks/chalk_mark", "blocks/ritual_altar",
                "entities/mystic_archer", "entities/mystic_mage", "entities/warlock", "entities/ghost",
                "entities/fairy", "entities/unicorn", "chests/ruined_mystic_portal", "blocks/mystic_bricks", "chests/wizard_tower",
                "entities/silver_dragon", "blocks/silver_dragon_egg"}) {
            helper.assertTrue(server.getLootData().getLootTable(ArcaneSpirits.id(table))
                    != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "loot table " + table);
        }
        long modifiers = server.registryAccess().registryOrThrow(ForgeRegistries.Keys.BIOME_MODIFIERS).keySet().stream()
                .filter(id -> id.getNamespace().equals(ArcaneSpirits.MODID)).count();
        // 3 spirits + 4 mystic mobs + mystic ore.
        helper.assertTrue(modifiers == 8, "biome modifiers: " + modifiers);
        helper.succeed();
    }

    @GameTest(template = "floor", timeoutTicks = 100)
    public static void spiritsLive(GameTestHelper helper) {
        var fire = helper.spawn(ModRegistry.FIRE_SPIRIT.get(), new BlockPos(2, 2, 6));
        var frost = helper.spawn(ModRegistry.FROST_SPIRIT.get(), new BlockPos(4, 2, 6));
        var dark = helper.spawn(ModRegistry.DARK_SPIRIT.get(), new BlockPos(6, 2, 6));
        helper.assertTrue(fire.getMaxHealth() == 20.0F, "spirit health");
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(fire.isAlive() && frost.isAlive() && dark.isAlive(), "spirits survive ticking");
            fire.discard();
            frost.discard();
            dark.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "floor", timeoutTicks = 100)
    public static void boltDamagesTarget(GameTestHelper helper) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 1, 6));
        ServerPlayer owner = player(helper, "bolt");
        Vec3 from = helper.absoluteVec(new Vec3(4.5, 1.4, 2.5));
        Vec3 to = pig.position().add(0, 0.4, 0).subtract(from);
        SpellBoltEntity bolt = new SpellBoltEntity(helper.getLevel(), owner, Element.DARK, 1);
        bolt.setPos(from);
        bolt.shoot(to.x, to.y, to.z, 1.0F, 0.0F);
        helper.getLevel().addFreshEntity(bolt);
        helper.succeedWhen(() -> helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "pig was not hit"));
    }

    @GameTest(template = "floor", batch = "casting")
    public static void everySpellCasts(GameTestHelper helper) {
        ServerPlayer player = player(helper, "caster");
        PlayerMagic magic = MagicCapability.get(player);
        helper.assertTrue(magic != null, "capability attached");
        for (Element element : Element.values()) magic.setLevel(element, 10);
        helper.assertTrue(magic.maxMana() == 120, "max mana " + magic.maxMana());
        for (Spell spell : Spell.values()) {
            magic.setMana(120);
            Vec3 pos = helper.absoluteVec(new Vec3(4.5, 1.0, 1.5));
            player.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
            helper.assertTrue(SpellCasting.cast(player, spell), "cast failed: " + spell.id());
            helper.assertTrue(magic.mana() < 120, "mana not spent: " + spell.id());
            helper.assertTrue(!SpellCasting.cast(player, spell), "cooldown ignored: " + spell.id());
        }
        SpellCasting.removeShield(player, magic);
        helper.assertTrue(player.getAbsorptionAmount() == 0.0F, "shield left absorption behind");
        magic.setMana(0);
        magic.setCooldown(Spell.FIREBALL, 0);
        helper.assertTrue(!SpellCasting.cast(player, Spell.FIREBALL), "cast without mana");

        PlayerMagic copy = new PlayerMagic();
        copy.load(magic.save());
        helper.assertTrue(copy.level(Element.FROST) == 10, "levels survive saving");
        // Storm zones keep hurting for seconds; remove them so they can not reach other tests.
        AABB around = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(48);
        helper.assertTrue(!helper.getLevel().getEntitiesOfClass(SpellZoneEntity.class, around).isEmpty(), "no storm zone");
        helper.getLevel().getEntitiesOfClass(SpellZoneEntity.class, around).forEach(SpellZoneEntity::discard);
        helper.getLevel().getEntitiesOfClass(SpellBoltEntity.class, around).forEach(SpellBoltEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "floor", batch = "progression")
    public static void orbsRaiseActiveElement(GameTestHelper helper) {
        PlayerMagic magic = new PlayerMagic();
        magic.setActive(Element.FROST);
        for (int i = 0; i < 15; i++) magic.addOrb(); // 3 orbs * 5 points
        helper.assertTrue(magic.level(Element.FROST) == 2, "frost level " + magic.level(Element.FROST));
        helper.assertTrue(magic.level(Element.FIRE) == 1, "fire must not grow");
        helper.succeed();
    }

    @GameTest(template = "floor", batch = "menus")
    public static void bookAndTableWork(GameTestHelper helper) {
        ServerPlayer player = player(helper, "menus");
        ItemStack book = new ItemStack(ModRegistry.SPELL_BOOK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, book);

        SpellBookMenu bookMenu = new SpellBookMenu(1, player.getInventory(), InteractionHand.MAIN_HAND);
        helper.assertTrue(!bookMenu.getSlot(0).mayPlace(new ItemStack(ModRegistry.scroll(Spell.ICE_ARROW))), "wrong slot");
        bookMenu.getSlot(3).set(new ItemStack(ModRegistry.scroll(Spell.ICE_ARROW)));
        helper.assertTrue(SpellBookItem.isLearned(book, Spell.ICE_ARROW), "spell not learned");
        helper.assertTrue(!bookMenu.getSlot(3).hasItem(), "scroll not consumed");
        helper.assertTrue(SpellBookItem.getSelected(book) == Spell.ICE_ARROW, "spell not selected");

        MageTableMenu table = new MageTableMenu(2, player.getInventory(), ContainerLevelAccess.NULL);
        table.getSlot(MageTableMenu.PAPER).set(new ItemStack(Items.PAPER, 2));
        table.getSlot(MageTableMenu.ESSENCE).set(new ItemStack(ModRegistry.DARK_ESSENCE.get(), 2));
        player.experienceLevel = 0;
        helper.assertTrue(!table.clickMenuButton(player, SpellType.ATTACK.ordinal()), "crafted without xp");
        player.experienceLevel = 5;
        helper.assertTrue(table.clickMenuButton(player, SpellType.TELEPORT.ordinal()), "craft failed");
        helper.assertTrue(table.getSlot(MageTableMenu.OUTPUT).getItem().is(ModRegistry.scroll(Spell.SHADOW_STEP)), "wrong scroll");
        helper.assertTrue(player.experienceLevel == 2, "xp cost, level " + player.experienceLevel);
        helper.succeed();
    }

    /** Builds the full ritual structure around (4, 2, 4): amethyst platform below, chalk square around. */
    private static BlockPos buildRitual(GameTestHelper helper) {
        BlockPos altar = new BlockPos(4, 2, 4);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.setBlock(altar.offset(dx, -1, dz), Blocks.AMETHYST_BLOCK);
                if (dx != 0 || dz != 0) helper.setBlock(altar.offset(dx, 0, dz), ModRegistry.CHALK_MARK.get());
            }
        }
        helper.setBlock(altar, ModRegistry.RITUAL_ALTAR.get());
        return altar;
    }

    @GameTest(template = "floor", batch = "ritual")
    public static void ritualUpgradesIngots(GameTestHelper helper) {
        ServerPlayer player = player(helper, "ritual");
        BlockPos altarPos = buildRitual(helper);
        BlockPos absolute = helper.absolutePos(altarPos);
        RitualAltarBlockEntity altar = (RitualAltarBlockEntity) helper.getLevel().getBlockEntity(absolute);
        helper.assertTrue(altar != null, "altar block entity");
        helper.assertTrue(Ritual.checkStructure(helper.getLevel(), absolute).isEmpty(), "structure not recognised");

        ItemStack scroll = new ItemStack(ModRegistry.UPGRADE_SCROLL.get(), 2);
        helper.assertTrue(!Ritual.perform(helper.getLevel(), absolute, player, scroll), "ritual on an empty altar");
        helper.assertTrue(scroll.getCount() == 2, "scroll used by a failed ritual");

        helper.assertTrue(altar.insert(new ItemStack(ModRegistry.elementIngot(Element.FIRE), 3)), "ingots not accepted");
        helper.assertTrue(altar.insert(new ItemStack(Items.AMETHYST_SHARD, 2)), "amethyst not accepted");
        helper.assertTrue(!altar.insert(new ItemStack(Items.DIRT)), "dirt accepted");
        helper.assertTrue(Ritual.perform(helper.getLevel(), absolute, player, scroll), "ritual failed");
        helper.assertTrue(scroll.getCount() == 1, "scroll not used");
        helper.assertTrue(altar.ingot().getCount() == 1 && altar.catalyst().isEmpty(), "wrong ingredients left");
        int made = 0;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(3))) {
            if (item.getItem().is(ModRegistry.amethystIngot(Element.FIRE))) made += item.getItem().getCount();
        }
        helper.assertTrue(made == 2, "amethyst ingots made: " + made);
        altar.takeAll();
        // An empty altar must still send a non-empty update, or clients keep showing the old items.
        helper.assertTrue(altar.getUpdateTag().contains("Ingot") && altar.getUpdateTag().contains("Catalyst"),
                "empty altar sends an empty update");
        altar.insert(new ItemStack(ModRegistry.elementIngot(Element.FIRE), 1));

        // Without one chalk mark the ritual must refuse.
        helper.setBlock(altarPos.offset(1, 0, 1), Blocks.AIR);
        altar.insert(new ItemStack(Items.AMETHYST_SHARD, 1));
        helper.assertTrue(!Ritual.perform(helper.getLevel(), absolute, player, scroll), "ritual without full chalk square");
        helper.succeed();
    }

    @GameTest(template = "floor", batch = "armor")
    public static void armorGivesBonuses(GameTestHelper helper) {
        ServerPlayer player = player(helper, "armor");
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            player.setItemSlot(slot, new ItemStack(ModRegistry.armor(Element.FROST, ArmorTier.MYSTIC, slot)));
        }
        helper.assertTrue(ArmorBonus.fullSet(player) == Element.FROST, "frost set not detected");
        helper.assertTrue(!ArmorBonus.upgradedSet(player), "mystic set counted as upgraded");
        helper.assertTrue(Math.abs(ArmorBonus.costMultiplier(player, Element.FROST) - 0.84) < 1.0E-6, "frost cost");
        helper.assertTrue(ArmorBonus.costMultiplier(player, Element.FIRE) == 1.0, "fire must not be cheaper");

        PlayerMagic magic = MagicCapability.get(player);
        magic.setMana(100);
        magic.setCooldown(Spell.ICE_ARROW, 0);
        helper.assertTrue(SpellCasting.cast(player, Spell.ICE_ARROW), "cast in armor");
        // Ice Arrow costs 15, with -16% it is 13.
        helper.assertTrue(magic.mana() == 87, "mana left " + magic.mana());

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100));
        helper.assertTrue(!player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "frost set must block slowness");

        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            player.setItemSlot(slot, new ItemStack(ModRegistry.armor(Element.FROST, ArmorTier.AMETHYST, slot)));
        }
        helper.assertTrue(ArmorBonus.upgradedSet(player), "amethyst set not detected");
        helper.succeed();
    }

    /** Spawns a mob without AI and runs the same spawn setup as a spawn egg (element, equipment). */
    private static <E extends Mob> E spawnPrepared(GameTestHelper helper, EntityType<E> type, BlockPos pos) {
        E mob = helper.spawnWithNoFreeWill(type, pos);
        mob.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(helper.absolutePos(pos)),
                MobSpawnType.SPAWN_EGG, null, null);
        return mob;
    }

    @GameTest(template = "floor", timeoutTicks = 100, batch = "mobs")
    public static void mysticMobsSpawnArmed(GameTestHelper helper) {
        List<Mob> mobs = List.of(
                spawnPrepared(helper, ModRegistry.MYSTIC_ARCHER.get(), new BlockPos(1, 2, 6)),
                spawnPrepared(helper, ModRegistry.MYSTIC_MAGE.get(), new BlockPos(3, 2, 6)),
                spawnPrepared(helper, ModRegistry.WARLOCK.get(), new BlockPos(5, 2, 6)),
                spawnPrepared(helper, ModRegistry.GHOST.get(), new BlockPos(7, 2, 6)));
        for (Mob mob : mobs.subList(0, 3)) {
            int pieces = 0;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = mob.getItemBySlot(slot);
                if (stack.isEmpty()) continue;
                helper.assertTrue(stack.getItem() instanceof MagicArmorItem armor
                        && armor.element() == ((AbstractMysticMob) mob).element(), "foreign armor on " + mob);
                helper.assertTrue(stack.getDamageValue() >= stack.getMaxDamage() * 0.85, "armor not broken enough");
                pieces++;
            }
            helper.assertTrue(pieces >= 1, "no armor on " + mob);
        }
        helper.assertTrue(mobs.get(0).getMainHandItem().is(Items.BOW), "archer without bow");
        helper.assertTrue(((AbstractMysticMob) mobs.get(2)).element() == Element.DARK, "warlock is always dark");
        helper.assertTrue(mobs.get(3).getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "ghost wears armor");
        helper.runAfterDelay(40, () -> {
            for (Mob mob : mobs) {
                helper.assertTrue(mob.isAlive(), "died while ticking: " + mob);
                mob.discard();
            }
            helper.succeed();
        });
    }

    @GameTest(template = "floor", batch = "world", timeoutTicks = 400)
    public static void magicIslandGenerates(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        helper.assertTrue(server.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .containsKey(ArcaneSpirits.id("ruined_mystic_portal")), "ruined portal structure");
        for (int i = 1; i <= 2; i++) {
            helper.assertTrue(helper.getLevel().getStructureManager()
                    .get(ArcaneSpirits.id("ruined_mystic_portal/portal_" + i)).isPresent(), "ruined portal template " + i);
        }
        ServerLevel magic = server.getLevel(ModDimensions.MAGIC_WORLD);
        helper.assertTrue(magic != null, "magic world not loaded");
        BlockPos center = MagicTravel.surface(magic, BlockPos.ZERO);
        helper.assertTrue(center != null && center.getY() > 80, "no island at the center: " + center);
        helper.assertTrue(MagicTravel.surface(magic, new BlockPos(400, 0, 0)) == null, "land outside the island");

        // The wizard tower is built once, with its wizard and his trades.
        BlockPos tower = WizardTower.ensureBuilt(magic);
        helper.assertTrue(tower != null, "wizard tower not built");
        helper.assertTrue(tower.equals(WizardTower.ensureBuilt(magic)), "second tower built");
        var wizards = magic.getEntitiesOfClass(WizardEntity.class, new AABB(tower).inflate(16));
        helper.assertTrue(wizards.size() == 1, "wizards in the tower: " + wizards.size());
        helper.assertTrue(!wizards.get(0).getOffers().isEmpty(), "wizard has nothing to sell");
        for (MerchantOffer offer : wizards.get(0).getOffers()) {
            helper.assertTrue(offer.getBaseCostA().is(Items.AMETHYST_SHARD), "a trade not paid in amethyst");
        }

        // The dragon islet: built once, with its altar.
        BlockPos dragonAltar = DragonIsland.ensureBuilt(magic);
        helper.assertTrue(dragonAltar != null, "dragon islet not built");
        helper.assertTrue(dragonAltar.equals(DragonIsland.ensureBuilt(magic)), "second islet built");
        helper.assertTrue(magic.getBlockState(dragonAltar).is(ModRegistry.DRAGON_ALTAR.get()), "no dragon altar on the islet");
        helper.assertTrue(dragonAltar.getZ() < -150, "islet not beyond the island edge: " + dragonAltar);

        // The first arrival builds the island portal, the second one finds it (POI) instead of building another.
        var first = MysticPortal.islandPortalArrival(magic);
        var second = MysticPortal.islandPortalArrival(magic);
        helper.assertTrue(first.distanceTo(second) < 0.01, "second portal built: " + first + " / " + second);
        helper.succeed();
    }

    @GameTest(template = "floor", batch = "portal")
    public static void portalAwakensAfterRepair(GameTestHelper helper) {
        ServerPlayer player = player(helper, "portal");
        BlockPos origin = new BlockPos(1, 1, 4);
        for (int along = 0; along < MysticPortal.WIDTH; along++) {
            for (int up = 0; up < MysticPortal.HEIGHT; up++) {
                if (MysticPortal.Frame.isBorder(along, up)) helper.setBlock(origin.offset(along, up, 0), ModRegistry.MYSTIC_BRICKS.get());
            }
        }
        // A ruined frame: one cracked brick.
        helper.setBlock(origin.offset(0, 2, 0), ModRegistry.CRACKED_MYSTIC_BRICKS.get());
        ItemStack scroll = new ItemStack(ModRegistry.AWAKENING_SCROLL.get(), 2);
        BlockPos clicked = helper.absolutePos(origin);
        helper.assertTrue(!MysticPortal.tryActivate(helper.getLevel(), clicked, player, scroll), "ruined frame awakened");
        helper.assertTrue(scroll.getCount() == 2, "scroll spent on a failure");

        helper.setBlock(origin.offset(0, 2, 0), ModRegistry.MYSTIC_BRICKS.get());
        helper.assertTrue(MysticPortal.tryActivate(helper.getLevel(), clicked, player, scroll), "repaired frame did not awaken");
        helper.assertTrue(scroll.getCount() == 1, "scroll not spent");
        for (int along = 1; along <= 2; along++) {
            for (int up = 1; up <= 3; up++) {
                helper.assertBlockPresent(ModRegistry.MYSTIC_PORTAL.get(), origin.offset(along, up, 0));
            }
        }
        // Breaking the frame closes the portal.
        helper.setBlock(origin.offset(0, 2, 0), Blocks.AIR);
        helper.assertBlockNotPresent(ModRegistry.MYSTIC_PORTAL.get(), origin.offset(2, 3, 0));
        helper.succeed();
    }

    @GameTest(template = "floor", batch = "pets")
    public static void dragonIsTamedFedAndGrows(GameTestHelper helper) {
        ServerPlayer player = player(helper, "keeper");
        MiniDragonEntity dragon = helper.spawnWithNoFreeWill(ModRegistry.MINI_DRAGON.get(), new BlockPos(4, 1, 4));
        dragon.setBaby(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.FIRE_ESSENCE.get(), 64));
        for (int i = 0; i < 64 && !dragon.isTame(); i++) dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(dragon.isTame(), "dragon not tamed");
        helper.assertTrue(player.getUUID().equals(dragon.getOwnerUUID()), "dragon tamed by someone else");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKED_BEEF, 4));
        helper.assertTrue(dragon.isMeat(player.getMainHandItem()), "beef is not meat");
        int before = dragon.getAge();
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(dragon.getAge() > before, "feeding did not speed up growth: " + before + " -> " + dragon.getAge());
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "food not eaten");
        dragon.setAge(0);
        helper.assertTrue(!dragon.isBaby(), "dragon did not grow up");
        dragon.discard();
        helper.succeed();
    }

    @GameTest(template = "floor", batch = "pets")
    public static void bondCrystalCallsPet(GameTestHelper helper) {
        ServerPlayer player = player(helper, "bond");
        FairyEntity fairy = helper.spawnWithNoFreeWill(ModRegistry.FAIRY.get(), new BlockPos(7, 1, 7));
        ItemStack crystal = new ItemStack(ModRegistry.BOND_CRYSTAL.get());
        helper.assertTrue(!BondSummons.bind(player, crystal, fairy), "bound a wild fairy");
        fairy.setTame(true);
        fairy.setOwnerUUID(player.getUUID());
        helper.assertTrue(BondSummons.bind(player, crystal, fairy), "own fairy not bound");
        helper.assertTrue(fairy.getUUID().equals(BondSummons.boundId(crystal)), "crystal does not remember the fairy");
        helper.assertTrue(fairy.distanceTo(player) > 3, "test setup: fairy too close");
        BondSummons.summon(player, fairy.getUUID());
        helper.assertTrue(fairy.distanceTo(player) < 1.5, "fairy not called, distance " + fairy.distanceTo(player));
        fairy.discard();
        helper.succeed();
    }

    @GameTest(template = "floor", batch = "demon", timeoutTicks = 200)
    public static void pigSacrificeSummonsDemon(GameTestHelper helper) {
        ServerPlayer player = player(helper, "summoner");
        BlockPos altar = new BlockPos(4, 2, 4);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.setBlock(altar.offset(dx, -1, dz), Blocks.NETHER_BRICKS);
                if (dx != 0 || dz != 0) helper.setBlock(altar.offset(dx, 0, dz), ModRegistry.CHALK_MARK.get());
            }
        }
        helper.setBlock(altar, ModRegistry.RITUAL_ALTAR.get());
        BlockPos absolute = helper.absolutePos(altar);
        ItemStack scroll = new ItemStack(ModRegistry.DEMON_SCROLL.get(), 2);
        helper.assertTrue(!Ritual.summonDemon(helper.getLevel(), absolute, player, scroll), "summoned without a sacrifice");
        helper.assertTrue(scroll.getCount() == 2, "scroll spent on a failure");

        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(6, 2, 4));
        helper.assertTrue(Ritual.summonDemon(helper.getLevel(), absolute, player, scroll), "summoning failed");
        helper.assertTrue(pig.isRemoved(), "the pig was not sacrificed");
        helper.assertTrue(scroll.getCount() == 1, "scroll not spent");
        var demons = helper.getLevel().getEntitiesOfClass(DemonEntity.class, new AABB(absolute).inflate(4));
        helper.assertTrue(demons.size() == 1, "demons: " + demons.size());
        DemonEntity demon = demons.get(0);
        helper.assertTrue(demon.getMaxHealth() == 400.0F, "demon health " + demon.getMaxHealth());
        helper.assertTrue(demon.getPose() == net.minecraft.world.entity.Pose.EMERGING, "demon does not rise from the altar");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(demon.isAlive(), "demon died while rising");
            demon.discard();
            helper.succeed();
        });
    }

    /** Own batch: the crater is wider than the test area and must not break neighbouring tests. */
    @GameTest(template = "floor", batch = "demon_blast")
    public static void demonExplosionLeavesStaff(GameTestHelper helper) {
        DemonEntity demon = helper.spawnWithNoFreeWill(ModRegistry.DEMON.get(), new BlockPos(4, 2, 4));
        demon.detonate(helper.getLevel());
        boolean staff = false;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, demon.getBoundingBox().inflate(4))) {
            if (item.getItem().is(ModRegistry.FIRE_STAFF.get())) staff = true;
        }
        helper.assertTrue(staff, "no staff after the explosion");
        // The crater: the stone floor under the demon (relative y = 1) and its neighbours are gone.
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, 4));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(7, 1, 4));
        demon.discard();
        helper.succeed();
    }

    @GameTest(template = "floor", batch = "staff")
    public static void fireBeamBurnsTarget(GameTestHelper helper) {
        ServerPlayer player = player(helper, "beam");
        // The floor template is placed one block up: its stone is at relative y = 1, so stand on it at y = 2.
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 7));
        Vec3 from = helper.absoluteVec(new Vec3(4.5, 2.4, 3.5));
        Vec3 to = pig.position().add(0, 0.4, 0);
        FireBeam.Result beam = FireBeam.fire(helper.getLevel(), player, from, to.subtract(from), 16.0, 9.0F, true);
        helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "pig not hit by the beam: from " + from + " to " + beam.end()
                + ", pig at " + pig.position() + ", candidates " + beam.candidates() + ", hits " + beam.hits()
                + ", stopped by " + helper.getLevel().getBlockState(BlockPos.containing(beam.end())));
        helper.assertTrue(pig.isOnFire(), "pig not burning");
        helper.assertTrue(new ItemStack(ModRegistry.FIRE_STAFF.get()).getMaxDamage() == 0, "the staff must never break");
        pig.discard();
        helper.succeed();
    }

    @GameTest(template = "floor", batch = "silver_dragon", timeoutTicks = 200)
    public static void sacrificeWakesSilverDragon(GameTestHelper helper) {
        ServerPlayer player = player(helper, "dragon_keeper");
        BlockPos altar = new BlockPos(4, 2, 4);
        helper.setBlock(altar, ModRegistry.DRAGON_ALTAR.get());
        BlockPos absolute = helper.absolutePos(altar);
        helper.assertTrue(!DragonRitual.trySummon(helper.getLevel(), absolute, player), "summoned without a sacrifice");

        MiniDragonEntity pet = helper.spawnWithNoFreeWill(ModRegistry.MINI_DRAGON.get(), new BlockPos(6, 2, 4));
        pet.setTame(true);
        pet.setOwnerUUID(player.getUUID());
        // The first use only warns, the second one sacrifices.
        helper.assertTrue(!DragonRitual.trySummon(helper.getLevel(), absolute, player), "no confirmation asked");
        helper.assertTrue(pet.isAlive(), "pet sacrificed without confirmation");
        helper.assertTrue(DragonRitual.trySummon(helper.getLevel(), absolute, player), "summoning failed");
        helper.assertTrue(pet.isRemoved(), "the little dragon was not sacrificed");
        var dragons = helper.getLevel().getEntitiesOfClass(SilverDragonEntity.class, new AABB(absolute).inflate(16));
        helper.assertTrue(dragons.size() == 1, "silver dragons: " + dragons.size());
        SilverDragonEntity dragon = dragons.get(0);
        helper.assertTrue(absolute.equals(dragon.home()), "dragon does not know its altar");
        helper.assertTrue(!DragonRitual.trySummon(helper.getLevel(), absolute, player), "a second dragon while one is awake");

        // The reward appears on the altar.
        dragon.spawnReward(helper.getLevel());
        helper.assertBlockPresent(ModRegistry.SILVER_DRAGON_EGG.get(), altar.above());
        boolean cloak = false, eye = false;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(3))) {
            if (item.getItem().is(ModRegistry.DRAGON_CLOAK.get())) cloak = true;
            if (item.getItem().is(ModRegistry.DRAGON_EYE.get())) eye = true;
        }
        helper.assertTrue(cloak && eye, "reward missing: cloak " + cloak + ", eye " + eye);
        dragon.discard();
        helper.succeed();
    }

    @GameTest(template = "floor", batch = "dragon_items")
    public static void dragonCloakAndEye(GameTestHelper helper) {
        ServerPlayer player = player(helper, "rider");
        player.getAbilities().mayfly = false;
        ItemStack cloak = new ItemStack(ModRegistry.DRAGON_CLOAK.get());
        player.setItemSlot(EquipmentSlot.CHEST, cloak);
        DragonCloakItem.updateFlight(player);
        helper.assertTrue(player.getAbilities().mayfly, "the cloak does not give flight");
        helper.assertTrue(cloak.canElytraFly(player), "the cloak does not glide");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        DragonCloakItem.updateFlight(player);
        helper.assertTrue(!player.getAbilities().mayfly, "flight stays after taking the cloak off");

        PlayerMagic magic = MagicCapability.get(player);
        magic.setMana(100);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 4));
        helper.assertTrue(DragonEyeItem.cast(player, DragonEyeItem.DragonSpell.ROAR), "roar not cast");
        helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "roar did not hurt the pig");
        helper.assertTrue(magic.mana() == 70, "roar mana: " + magic.mana());
        helper.assertTrue(DragonEyeItem.cast(player, DragonEyeItem.DragonSpell.WINGS), "wings not cast");
        helper.assertTrue(player.hasEffect(MobEffects.SLOW_FALLING), "no slow falling after wings");
        helper.assertTrue(DragonEyeItem.cast(player, DragonEyeItem.DragonSpell.BREATH), "breath not cast");
        var fireballs = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.DragonFireball.class,
                player.getBoundingBox().inflate(4));
        helper.assertTrue(!fireballs.isEmpty(), "no dragon fireball");
        fireballs.forEach(net.minecraft.world.entity.Entity::discard);
        helper.assertTrue(magic.mana() == 25, "mana after three spells: " + magic.mana());
        magic.setMana(10);
        helper.assertTrue(!DragonEyeItem.cast(player, DragonEyeItem.DragonSpell.ROAR), "cast without mana");
        pig.discard();
        helper.succeed();
    }
}
