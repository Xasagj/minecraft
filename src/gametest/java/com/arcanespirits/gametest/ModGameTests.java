package com.arcanespirits.gametest;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.SpellBoltEntity;
import com.arcanespirits.item.SpellBookItem;
import com.arcanespirits.magic.Element;
import com.arcanespirits.magic.MagicCapability;
import com.arcanespirits.magic.PlayerMagic;
import com.arcanespirits.magic.Spell;
import com.arcanespirits.magic.SpellCasting;
import com.arcanespirits.magic.SpellType;
import com.arcanespirits.menu.MageTableMenu;
import com.arcanespirits.menu.SpellBookMenu;
import com.arcanespirits.registry.ModRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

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
        for (String recipe : new String[]{"spell_book", "mage_table"}) {
            helper.assertTrue(server.getRecipeManager().byKey(ArcaneSpirits.id(recipe)).isPresent(), "recipe " + recipe);
        }
        for (String advancement : new String[]{"root", "first_cast", "element_master", "all_elements"}) {
            helper.assertTrue(server.getAdvancements().getAdvancement(ArcaneSpirits.id(advancement)) != null,
                    "advancement " + advancement);
        }
        for (String table : new String[]{"entities/fire_spirit", "entities/frost_spirit", "entities/dark_spirit", "blocks/mage_table"}) {
            helper.assertTrue(server.getLootData().getLootTable(ArcaneSpirits.id(table))
                    != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "loot table " + table);
        }
        long modifiers = server.registryAccess().registryOrThrow(ForgeRegistries.Keys.BIOME_MODIFIERS).keySet().stream()
                .filter(id -> id.getNamespace().equals(ArcaneSpirits.MODID)).count();
        helper.assertTrue(modifiers == 3, "biome modifiers: " + modifiers);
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
}
