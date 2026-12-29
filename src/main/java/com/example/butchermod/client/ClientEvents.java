package com.example.butchermod.client;

import com.example.butchermod.ButcherMod;
import net.minecraft.client.player.Input;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class ClientEvents {
    @Mod.EventBusSubscriber(modid = ButcherMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ButcherMod.BUTCHER.get(), ButcherRenderer::new);
            event.registerEntityRenderer(ButcherMod.HARPOON.get(), HarpoonRenderer::new);
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(ButcherModel.LAYER, ButcherModel::createLayer);
            event.registerLayerDefinition(HarpoonRenderer.LAYER, HarpoonRenderer::createLayer);
        }
    }

    @Mod.EventBusSubscriber(modid = ButcherMod.MODID, value = Dist.CLIENT)
    public static final class ForgeBus {
        /** Blocks walking, jumping and sneaking while pinned. The camera stays free. */
        @SubscribeEvent
        public static void pinned(MovementInputUpdateEvent event) {
            if (!event.getEntity().hasEffect(ButcherMod.PINNED.get())) return;
            Input input = event.getInput();
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }
}
