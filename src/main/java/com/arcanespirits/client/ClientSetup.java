package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.entity.DarkSpiritEntity;
import com.arcanespirits.entity.FairyEntity;
import com.arcanespirits.entity.FireSpiritEntity;
import com.arcanespirits.entity.FrostSpiritEntity;
import com.arcanespirits.entity.GhostEntity;
import com.arcanespirits.entity.MysticArcherEntity;
import com.arcanespirits.entity.MysticMageEntity;
import com.arcanespirits.entity.WarlockEntity;
import com.arcanespirits.registry.ModRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ArcaneSpirits.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final KeyMapping RADIAL_KEY = new KeyMapping("key.arcanespirits.radial",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.arcanespirits");

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModRegistry.SPELL_BOOK_MENU.get(), SpellBookScreen::new);
            MenuScreens.register(ModRegistry.MAGE_TABLE_MENU.get(), MageTableScreen::new);
        });
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(RADIAL_KEY);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "mana", ManaOverlay.INSTANCE);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SpiritModel.LAYER, SpiritModel::createLayer);
        event.registerLayerDefinition(MysticHumanoidModel.LAYER, MysticHumanoidModel::createLayer);
        event.registerLayerDefinition(MagicBatModel.LAYER, MagicBatModel::createLayer);
        event.registerLayerDefinition(WizardArmorModel.LAYER, WizardArmorModel::createLayer);
        event.registerLayerDefinition(DemonRenderer.EXTRAS, DemonRenderer::createExtrasLayer);
        event.registerLayerDefinition(SilverDragonModel.LAYER, SilverDragonModel::createLayer);
        event.registerLayerDefinition(MiniDragonModel.LAYER, MiniDragonModel::createLayer);
        event.registerLayerDefinition(PetRenderers.Unicorn.LAYER, PetRenderers.Unicorn::createLayer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModRegistry.SPELL_BOLT.get(), context -> new ThrownItemRenderer<>(context, 0.9F, true));
        event.registerEntityRenderer(ModRegistry.FIRE_SPIRIT.get(),
                context -> new SpiritRenderer<FireSpiritEntity>(context, "fire_spirit"));
        event.registerEntityRenderer(ModRegistry.FROST_SPIRIT.get(),
                context -> new SpiritRenderer<FrostSpiritEntity>(context, "frost_spirit"));
        event.registerEntityRenderer(ModRegistry.DARK_SPIRIT.get(),
                context -> new SpiritRenderer<DarkSpiritEntity>(context, "dark_spirit"));
        event.registerEntityRenderer(ModRegistry.SPELL_ZONE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModRegistry.MYSTIC_ARCHER.get(),
                context -> new MysticMobRenderer<MysticArcherEntity>(context, "mystic_archer", false));
        event.registerEntityRenderer(ModRegistry.MYSTIC_MAGE.get(),
                context -> new MysticMobRenderer<MysticMageEntity>(context, "mystic_mage", false));
        event.registerEntityRenderer(ModRegistry.WARLOCK.get(),
                context -> new MysticMobRenderer<WarlockEntity>(context, "warlock", false));
        event.registerEntityRenderer(ModRegistry.GHOST.get(),
                context -> new MysticMobRenderer<GhostEntity>(context, "ghost", true));
        event.registerBlockEntityRenderer(ModRegistry.RITUAL_ALTAR_ENTITY.get(), AltarRenderer::new);
        event.registerEntityRenderer(ModRegistry.FAIRY.get(), context -> new SpiritRenderer<FairyEntity>(context, "fairy"));
        event.registerEntityRenderer(ModRegistry.MAGIC_BAT.get(), PetRenderers.Bat::new);
        event.registerEntityRenderer(ModRegistry.UNICORN.get(), PetRenderers.Unicorn::new);
        event.registerEntityRenderer(ModRegistry.MINI_DRAGON.get(), PetRenderers.Dragon::new);
        event.registerEntityRenderer(ModRegistry.DEMON.get(), DemonRenderer::new);
        event.registerEntityRenderer(ModRegistry.WIZARD.get(), WizardRenderer::new);
        event.registerEntityRenderer(ModRegistry.SILVER_DRAGON.get(), SilverDragonRenderer::new);
    }

    /** The dragon cloak is drawn on players of both skin types. */
    @SubscribeEvent
    public static void playerLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) renderer.addLayer(new DragonCloakLayer(renderer));
        }
    }

    private ClientSetup() {}
}
