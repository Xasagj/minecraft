package com.arcanespirits.registry;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.block.ArcaneIceBlock;
import com.arcanespirits.block.FireTrailBlock;
import com.arcanespirits.block.MageTableBlock;
import com.arcanespirits.entity.DarkSpiritEntity;
import com.arcanespirits.entity.FireSpiritEntity;
import com.arcanespirits.entity.FrostSpiritEntity;
import com.arcanespirits.entity.SpellBoltEntity;
import com.arcanespirits.item.EssenceItem;
import com.arcanespirits.item.ScrollItem;
import com.arcanespirits.item.SpellBookItem;
import com.arcanespirits.magic.Element;
import com.arcanespirits.magic.Spell;
import com.arcanespirits.menu.MageTableMenu;
import com.arcanespirits.menu.SpellBookMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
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

    public static final RegistryObject<Item> FIRE_SPIRIT_EGG = tabItem("fire_spirit_spawn_egg",
            () -> new ForgeSpawnEggItem(FIRE_SPIRIT, 0xC8410F, 0xFFD24A, new Item.Properties()));
    public static final RegistryObject<Item> FROST_SPIRIT_EGG = tabItem("frost_spirit_spawn_egg",
            () -> new ForgeSpawnEggItem(FROST_SPIRIT, 0x7FD8F5, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> DARK_SPIRIT_EGG = tabItem("dark_spirit_spawn_egg",
            () -> new ForgeSpawnEggItem(DARK_SPIRIT, 0x1E0F33, 0x9B4DE0, new Item.Properties()));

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
    }

    private ModRegistry() {}
}
