package com.arcanespirits.registry;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.block.ArcaneIceBlock;
import com.arcanespirits.block.ChalkMarkBlock;
import com.arcanespirits.block.DragonAltarBlock;
import com.arcanespirits.block.FireTrailBlock;
import com.arcanespirits.block.MageTableBlock;
import com.arcanespirits.block.MysticPortalBlock;
import com.arcanespirits.block.RitualAltarBlock;
import com.arcanespirits.block.RitualAltarBlockEntity;
import com.arcanespirits.block.SilverDragonEggBlock;
import com.arcanespirits.entity.DarkSpiritEntity;
import com.arcanespirits.entity.DemonEntity;
import com.arcanespirits.entity.FairyEntity;
import com.arcanespirits.entity.FireSpiritEntity;
import com.arcanespirits.entity.FrostSpiritEntity;
import com.arcanespirits.entity.GhostEntity;
import com.arcanespirits.entity.MagicBatEntity;
import com.arcanespirits.entity.MiniDragonEntity;
import com.arcanespirits.entity.MysticArcherEntity;
import com.arcanespirits.entity.MysticMageEntity;
import com.arcanespirits.entity.SpellBoltEntity;
import com.arcanespirits.entity.SilverDragonEntity;
import com.arcanespirits.entity.SpellZoneEntity;
import com.arcanespirits.entity.UnicornEntity;
import com.arcanespirits.entity.WizardEntity;
import com.arcanespirits.entity.WarlockEntity;
import com.arcanespirits.item.ArmorTier;
import com.arcanespirits.item.AwakeningScrollItem;
import com.arcanespirits.item.BondCrystalItem;
import com.arcanespirits.item.DemonScrollItem;
import com.arcanespirits.item.DragonCloakItem;
import com.arcanespirits.item.DragonEyeItem;
import com.arcanespirits.item.EssenceItem;
import com.arcanespirits.item.FireStaffItem;
import com.arcanespirits.item.MagicArmorItem;
import com.arcanespirits.item.MagicArmorMaterial;
import com.arcanespirits.item.MysticCompassItem;
import com.arcanespirits.item.ScrollItem;
import com.arcanespirits.item.SpellBookItem;
import com.arcanespirits.item.UpgradeScrollItem;
import com.arcanespirits.magic.Element;
import com.arcanespirits.magic.Spell;
import com.arcanespirits.menu.MageTableMenu;
import com.arcanespirits.menu.SpellBookMenu;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class ModRegistry {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ArcaneSpirits.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ArcaneSpirits.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ArcaneSpirits.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ArcaneSpirits.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ArcaneSpirits.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ArcaneSpirits.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ArcaneSpirits.MODID);
    private static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(ForgeRegistries.POI_TYPES, ArcaneSpirits.MODID);

    /** Items in creative tab order. */
    private static final List<RegistryObject<Item>> TAB_ITEMS = new ArrayList<>();

    public static final RegistryObject<Block> MAGE_TABLE = BLOCKS.register("mage_table", () -> new MageTableBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.0F, 6.0F)
                    .sound(SoundType.STONE).lightLevel(s -> 7)));
    public static final RegistryObject<Block> ARCANE_ICE = BLOCKS.register("arcane_ice", () -> new ArcaneIceBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.ICE).friction(0.98F).strength(0.5F)
                    .sound(SoundType.GLASS).noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> FIRE_TRAIL = BLOCKS.register("fire_trail", () -> new FireTrailBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).noCollission().instabreak().noLootTable()
                    .replaceable().lightLevel(s -> 12).sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> MYSTIC_ORE = BLOCKS.register("mystic_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.copy(Blocks.IRON_ORE).lightLevel(s -> 3), UniformInt.of(2, 5)));
    public static final RegistryObject<Block> DEEPSLATE_MYSTIC_ORE = BLOCKS.register("deepslate_mystic_ore", () -> new DropExperienceBlock(
            BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_IRON_ORE).lightLevel(s -> 3), UniformInt.of(2, 5)));
    public static final RegistryObject<Block> CHALK_MARK = BLOCKS.register("chalk_mark", () -> new ChalkMarkBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).noCollission().noOcclusion().instabreak()
                    .sound(SoundType.CALCITE).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> RITUAL_ALTAR = BLOCKS.register("ritual_altar", () -> new RitualAltarBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(5.0F, 1200.0F)
                    .requiresCorrectToolForDrops().noOcclusion().sound(SoundType.AMETHYST).lightLevel(s -> 5)));

    public static final RegistryObject<Block> MYSTIC_BRICKS = BLOCKS.register("mystic_bricks", () -> new Block(
            BlockBehaviour.Properties.copy(Blocks.STONE_BRICKS).mapColor(MapColor.COLOR_PURPLE)));
    public static final RegistryObject<Block> CRACKED_MYSTIC_BRICKS = BLOCKS.register("cracked_mystic_bricks", () -> new Block(
            BlockBehaviour.Properties.copy(Blocks.CRACKED_STONE_BRICKS).mapColor(MapColor.COLOR_PURPLE)));
    public static final RegistryObject<Block> MYSTIC_PORTAL = BLOCKS.register("mystic_portal", () -> new MysticPortalBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).noCollission().strength(-1.0F)
                    .sound(SoundType.GLASS).lightLevel(s -> 11).noLootTable().pushReaction(PushReaction.BLOCK)));

    public static final RegistryObject<Block> DRAGON_ALTAR = BLOCKS.register("dragon_altar", () -> new DragonAltarBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable()
                    .noOcclusion().sound(SoundType.AMETHYST).lightLevel(s -> 7)));
    public static final RegistryObject<Block> SILVER_DRAGON_EGG = BLOCKS.register("silver_dragon_egg", () -> new SilverDragonEggBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 9.0F).requiresCorrectToolForDrops()
                    .noOcclusion().lightLevel(s -> 3).pushReaction(PushReaction.DESTROY)));

    /** Lets portals be found quickly, like the nether portal. */
    public static final RegistryObject<PoiType> MYSTIC_PORTAL_POI = POI_TYPES.register("mystic_portal",
            () -> new PoiType(ImmutableSet.copyOf(MYSTIC_PORTAL.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final RegistryObject<BlockEntityType<RitualAltarBlockEntity>> RITUAL_ALTAR_ENTITY =
            BLOCK_ENTITIES.register("ritual_altar",
                    () -> BlockEntityType.Builder.of(RitualAltarBlockEntity::new, RITUAL_ALTAR.get()).build(null));

    public static final RegistryObject<Item> SPELL_BOOK = tabItem("spell_book",
            () -> new SpellBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> MAGE_TABLE_ITEM = tabItem("mage_table",
            () -> new BlockItem(MAGE_TABLE.get(), new Item.Properties()));

    private static final Map<Spell, RegistryObject<Item>> SCROLLS = new EnumMap<>(Spell.class);

    static {
        for (Spell spell : Spell.values()) {
            SCROLLS.put(spell, tabItem(spell.id() + "_scroll",
                    () -> new ScrollItem(spell, new Item.Properties().stacksTo(16))));
        }
    }

    public static final RegistryObject<Item> FIRE_ESSENCE = tabItem("fire_essence",
            () -> new EssenceItem(Element.FIRE, new Item.Properties()));
    public static final RegistryObject<Item> FROST_ESSENCE = tabItem("frost_essence",
            () -> new EssenceItem(Element.FROST, new Item.Properties()));
    public static final RegistryObject<Item> DARK_ESSENCE = tabItem("dark_essence",
            () -> new EssenceItem(Element.DARK, new Item.Properties()));

    // Materials: ore -> raw -> mystic ingot (+ essence) -> elemental ingot (+ amethyst, ritual) -> amethyst ingot.
    public static final RegistryObject<Item> MYSTIC_ORE_ITEM = tabItem("mystic_ore",
            () -> new BlockItem(MYSTIC_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> DEEPSLATE_MYSTIC_ORE_ITEM = tabItem("deepslate_mystic_ore",
            () -> new BlockItem(DEEPSLATE_MYSTIC_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> RAW_MYSTIC = tabItem("raw_mystic", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MYSTIC_INGOT = tabItem("mystic_ingot", () -> new Item(new Item.Properties()));

    private static final Map<Element, RegistryObject<Item>> ELEMENT_INGOTS = new EnumMap<>(Element.class);
    private static final Map<Element, RegistryObject<Item>> AMETHYST_INGOTS = new EnumMap<>(Element.class);

    static {
        for (Element element : Element.values()) {
            ELEMENT_INGOTS.put(element, tabItem(element.id() + "_ingot", () -> new Item(new Item.Properties())));
        }
        for (Element element : Element.values()) {
            AMETHYST_INGOTS.put(element, tabItem(element.id() + "_amethyst_ingot",
                    () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON))));
        }
    }

    public static final RegistryObject<Item> CHALK = tabItem("chalk",
            () -> new ItemNameBlockItem(CHALK_MARK.get(), new Item.Properties()));
    public static final RegistryObject<Item> RITUAL_ALTAR_ITEM = tabItem("ritual_altar",
            () -> new BlockItem(RITUAL_ALTAR.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> UPGRADE_SCROLL = tabItem("upgrade_scroll",
            () -> new UpgradeScrollItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    // The magic world: portal bricks, the awakening scroll, the compass and the bond crystal.
    public static final RegistryObject<Item> MYSTIC_BRICKS_ITEM = tabItem("mystic_bricks",
            () -> new BlockItem(MYSTIC_BRICKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> CRACKED_MYSTIC_BRICKS_ITEM = tabItem("cracked_mystic_bricks",
            () -> new BlockItem(CRACKED_MYSTIC_BRICKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> AWAKENING_SCROLL = tabItem("awakening_scroll",
            () -> new AwakeningScrollItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> MYSTIC_COMPASS = tabItem("mystic_compass",
            () -> new MysticCompassItem(new Item.Properties().durability(32).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> BOND_CRYSTAL = tabItem("bond_crystal",
            () -> new BondCrystalItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> DEMON_SCROLL = tabItem("demon_scroll",
            () -> new DemonScrollItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> FIRE_STAFF = tabItem("fire_staff",
            () -> new FireStaffItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    // Silver Dragon rewards.
    public static final RegistryObject<Item> SILVER_DRAGON_EGG_ITEM = tabItem("silver_dragon_egg",
            () -> new BlockItem(SILVER_DRAGON_EGG.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> DRAGON_CLOAK = tabItem("dragon_cloak",
            () -> new DragonCloakItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> DRAGON_EYE = tabItem("dragon_eye",
            () -> new DragonEyeItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    /** material -> slot type -> item, e.g. fire_mystic_helmet, dark_amethyst_boots. */
    private static final Map<MagicArmorMaterial, Map<ArmorItem.Type, RegistryObject<Item>>> ARMOR = new EnumMap<>(MagicArmorMaterial.class);

    static {
        for (MagicArmorMaterial material : MagicArmorMaterial.values()) {
            Map<ArmorItem.Type, RegistryObject<Item>> pieces = new EnumMap<>(ArmorItem.Type.class);
            for (ArmorItem.Type type : ArmorItem.Type.values()) {
                Rarity rarity = material.tier() == ArmorTier.AMETHYST ? Rarity.UNCOMMON : Rarity.COMMON;
                pieces.put(type, tabItem(material.id() + "_" + type.getName(),
                        () -> new MagicArmorItem(material, type, new Item.Properties().rarity(rarity))));
            }
            ARMOR.put(material, pieces);
        }
    }

    public static final RegistryObject<EntityType<SpellBoltEntity>> SPELL_BOLT = ENTITIES.register("spell_bolt",
            () -> EntityType.Builder.<SpellBoltEntity>of(SpellBoltEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(2).build("spell_bolt"));

    public static final RegistryObject<EntityType<FireSpiritEntity>> FIRE_SPIRIT = ENTITIES.register("fire_spirit",
            () -> EntityType.Builder.<FireSpiritEntity>of(FireSpiritEntity::new, MobCategory.MONSTER).fireImmune()
                    .sized(0.4F, 0.65F).clientTrackingRange(8).build("fire_spirit"));
    public static final RegistryObject<EntityType<FrostSpiritEntity>> FROST_SPIRIT = ENTITIES.register("frost_spirit",
            () -> EntityType.Builder.<FrostSpiritEntity>of(FrostSpiritEntity::new, MobCategory.MONSTER)
                    .sized(0.4F, 0.65F).clientTrackingRange(8).build("frost_spirit"));
    public static final RegistryObject<EntityType<DarkSpiritEntity>> DARK_SPIRIT = ENTITIES.register("dark_spirit",
            () -> EntityType.Builder.<DarkSpiritEntity>of(DarkSpiritEntity::new, MobCategory.MONSTER)
                    .sized(0.4F, 0.65F).clientTrackingRange(8).build("dark_spirit"));
    public static final RegistryObject<EntityType<SpellZoneEntity>> SPELL_ZONE = ENTITIES.register("spell_zone",
            () -> EntityType.Builder.<SpellZoneEntity>of(SpellZoneEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(10).build("spell_zone"));
    public static final RegistryObject<EntityType<MysticArcherEntity>> MYSTIC_ARCHER = ENTITIES.register("mystic_archer",
            () -> EntityType.Builder.<MysticArcherEntity>of(MysticArcherEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("mystic_archer"));
    public static final RegistryObject<EntityType<MysticMageEntity>> MYSTIC_MAGE = ENTITIES.register("mystic_mage",
            () -> EntityType.Builder.<MysticMageEntity>of(MysticMageEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("mystic_mage"));
    public static final RegistryObject<EntityType<WarlockEntity>> WARLOCK = ENTITIES.register("warlock",
            () -> EntityType.Builder.<WarlockEntity>of(WarlockEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("warlock"));
    public static final RegistryObject<EntityType<GhostEntity>> GHOST = ENTITIES.register("ghost",
            () -> EntityType.Builder.<GhostEntity>of(GhostEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F).clientTrackingRange(8).build("ghost"));
    public static final RegistryObject<EntityType<FairyEntity>> FAIRY = ENTITIES.register("fairy",
            () -> EntityType.Builder.<FairyEntity>of(FairyEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.6F).clientTrackingRange(8).build("fairy"));
    public static final RegistryObject<EntityType<MagicBatEntity>> MAGIC_BAT = ENTITIES.register("magic_bat",
            () -> EntityType.Builder.<MagicBatEntity>of(MagicBatEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.6F).clientTrackingRange(8).build("magic_bat"));
    public static final RegistryObject<EntityType<UnicornEntity>> UNICORN = ENTITIES.register("unicorn",
            () -> EntityType.Builder.<UnicornEntity>of(UnicornEntity::new, MobCategory.CREATURE)
                    .sized(1.3964844F, 1.6F).clientTrackingRange(10).build("unicorn"));
    public static final RegistryObject<EntityType<DemonEntity>> DEMON = ENTITIES.register("demon",
            () -> EntityType.Builder.<DemonEntity>of(DemonEntity::new, MobCategory.MONSTER).fireImmune()
                    .sized(0.9F, 2.9F).clientTrackingRange(16).build("demon"));
    public static final RegistryObject<EntityType<SilverDragonEntity>> SILVER_DRAGON = ENTITIES.register("silver_dragon",
            () -> EntityType.Builder.<SilverDragonEntity>of(SilverDragonEntity::new, MobCategory.MONSTER).fireImmune()
                    .sized(5.0F, 3.0F).clientTrackingRange(20).build("silver_dragon"));
    public static final RegistryObject<EntityType<WizardEntity>> WIZARD = ENTITIES.register("wizard",
            () -> EntityType.Builder.<WizardEntity>of(WizardEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("wizard"));
    public static final RegistryObject<EntityType<MiniDragonEntity>> MINI_DRAGON = ENTITIES.register("mini_dragon",
            () -> EntityType.Builder.<MiniDragonEntity>of(MiniDragonEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 0.9F).clientTrackingRange(10).build("mini_dragon"));

    public static final RegistryObject<Item> FIRE_SPIRIT_EGG = tabItem("fire_spirit_spawn_egg",
            () -> new ForgeSpawnEggItem(FIRE_SPIRIT, 0xC8410F, 0xFFD24A, new Item.Properties()));
    public static final RegistryObject<Item> FROST_SPIRIT_EGG = tabItem("frost_spirit_spawn_egg",
            () -> new ForgeSpawnEggItem(FROST_SPIRIT, 0x7FD8F5, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> DARK_SPIRIT_EGG = tabItem("dark_spirit_spawn_egg",
            () -> new ForgeSpawnEggItem(DARK_SPIRIT, 0x1E0F33, 0x9B4DE0, new Item.Properties()));
    public static final RegistryObject<Item> MYSTIC_ARCHER_EGG = tabItem("mystic_archer_spawn_egg",
            () -> new ForgeSpawnEggItem(MYSTIC_ARCHER, 0x2F4A2A, 0x6FE3C8, new Item.Properties()));
    public static final RegistryObject<Item> MYSTIC_MAGE_EGG = tabItem("mystic_mage_spawn_egg",
            () -> new ForgeSpawnEggItem(MYSTIC_MAGE, 0x2A3F8F, 0xE0C060, new Item.Properties()));
    public static final RegistryObject<Item> WARLOCK_EGG = tabItem("warlock_spawn_egg",
            () -> new ForgeSpawnEggItem(WARLOCK, 0x15101F, 0xB03060, new Item.Properties()));
    public static final RegistryObject<Item> GHOST_EGG = tabItem("ghost_spawn_egg",
            () -> new ForgeSpawnEggItem(GHOST, 0xCFE8F0, 0x7FA8C0, new Item.Properties()));
    public static final RegistryObject<Item> FAIRY_EGG = tabItem("fairy_spawn_egg",
            () -> new ForgeSpawnEggItem(FAIRY, 0xFFC6EC, 0xFFF4A8, new Item.Properties()));
    public static final RegistryObject<Item> MAGIC_BAT_EGG = tabItem("magic_bat_spawn_egg",
            () -> new ForgeSpawnEggItem(MAGIC_BAT, 0x3B2A5C, 0x7FF0E0, new Item.Properties()));
    public static final RegistryObject<Item> UNICORN_EGG = tabItem("unicorn_spawn_egg",
            () -> new ForgeSpawnEggItem(UNICORN, 0xF4F1FF, 0xF0C060, new Item.Properties()));
    public static final RegistryObject<Item> MINI_DRAGON_EGG = tabItem("mini_dragon_spawn_egg",
            () -> new ForgeSpawnEggItem(MINI_DRAGON, 0xC8410F, 0x6FD6FF, new Item.Properties()));
    public static final RegistryObject<Item> DEMON_EGG = tabItem("demon_spawn_egg",
            () -> new ForgeSpawnEggItem(DEMON, 0x2A0A08, 0xFF6A1A, new Item.Properties()));
    public static final RegistryObject<Item> SILVER_DRAGON_SPAWN_EGG = tabItem("silver_dragon_spawn_egg",
            () -> new ForgeSpawnEggItem(SILVER_DRAGON, 0xC8D0DC, 0x6FA8FF, new Item.Properties()));
    public static final RegistryObject<Item> WIZARD_EGG = tabItem("wizard_spawn_egg",
            () -> new ForgeSpawnEggItem(WIZARD, 0x3A2A7A, 0xF0F0F0, new Item.Properties()));

    public static final RegistryObject<MenuType<SpellBookMenu>> SPELL_BOOK_MENU = MENUS.register("spell_book",
            () -> IForgeMenuType.create(SpellBookMenu::new));
    public static final RegistryObject<MenuType<MageTableMenu>> MAGE_TABLE_MENU = MENUS.register("mage_table",
            () -> IForgeMenuType.create(MageTableMenu::new));

    private static final RegistryObject<SoundEvent> CAST_FIRE = sound("cast_fire");
    private static final RegistryObject<SoundEvent> CAST_FROST = sound("cast_frost");
    private static final RegistryObject<SoundEvent> CAST_DARK = sound("cast_dark");

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.arcanespirits"))
                .icon(() -> new ItemStack(SPELL_BOOK.get()))
                .displayItems((parameters, output) -> TAB_ITEMS.forEach(item -> output.accept(item.get())))
                .build());
    }

    private static RegistryObject<Item> tabItem(String name, Supplier<? extends Item> supplier) {
        RegistryObject<Item> item = ITEMS.register(name, () -> supplier.get());
        TAB_ITEMS.add(item);
        return item;
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ArcaneSpirits.id(name)));
    }

    public static Item scroll(Spell spell) { return SCROLLS.get(spell).get(); }

    public static Item essence(Element element) {
        return switch (element) {
            case FIRE -> FIRE_ESSENCE.get();
            case FROST -> FROST_ESSENCE.get();
            case DARK -> DARK_ESSENCE.get();
        };
    }

    public static Item elementIngot(Element element) { return ELEMENT_INGOTS.get(element).get(); }

    public static Item amethystIngot(Element element) { return AMETHYST_INGOTS.get(element).get(); }

    public static Item armor(Element element, ArmorTier tier, ArmorItem.Type type) {
        return ARMOR.get(MagicArmorMaterial.of(element, tier)).get(type).get();
    }

    public static Item armor(Element element, ArmorTier tier, EquipmentSlot slot) {
        return armor(element, tier, armorType(slot));
    }

    public static ArmorItem.Type armorType(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> ArmorItem.Type.HELMET;
            case CHEST -> ArmorItem.Type.CHESTPLATE;
            case LEGS -> ArmorItem.Type.LEGGINGS;
            case FEET -> ArmorItem.Type.BOOTS;
            default -> throw new IllegalArgumentException("Not an armor slot: " + slot);
        };
    }

    public static SoundEvent castSound(Element element) {
        return switch (element) {
            case FIRE -> CAST_FIRE.get();
            case FROST -> CAST_FROST.get();
            case DARK -> CAST_DARK.get();
        };
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        SOUNDS.register(bus);
        TABS.register(bus);
        BLOCK_ENTITIES.register(bus);
        POI_TYPES.register(bus);
    }

    private ModRegistry() {}
}
