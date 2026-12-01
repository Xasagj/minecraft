package com.arcanespirits.client;

import com.arcanespirits.ArcaneSpirits;
import com.arcanespirits.item.SpellBookItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ArcaneSpirits.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused()) return;
        ClientMagic.tick();
        while (ClientSetup.RADIAL_KEY.consumeClick()) {
            if (mc.screen != null) continue;
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = mc.player.getItemInHand(hand);
                if (stack.getItem() instanceof SpellBookItem) {
                    mc.setScreen(new RadialMenuScreen(hand, stack));
                    break;
                }
            }
        }
    }

    private ClientEvents() {}
}
