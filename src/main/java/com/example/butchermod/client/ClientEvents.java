package com.example.butchermod.client;

import com.example.butchermod.ButcherMod;
import com.example.butchermod.ChalkProjectile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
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
            event.registerEntityRenderer(ButcherMod.PENANG.get(), PenangRenderer::new);
            event.registerEntityRenderer(ButcherMod.SMALL_PENANG.get(), SmallPenangRenderer::new);
            event.registerEntityRenderer(ButcherMod.CHALK_PROJECTILE.get(),
                    context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<ChalkProjectile>(context));
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(ButcherModel.LAYER, ButcherModel::createLayer);
            event.registerLayerDefinition(HarpoonRenderer.LAYER, HarpoonRenderer::createLayer);
            event.registerLayerDefinition(HarpoonRenderer.BAND_LAYER, HarpoonRenderer::createBandLayer);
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

        private static Vec3 anchor;

        /** Holds the pinned player on one spot, whatever pushes them. Gravity still applies. */
        @SubscribeEvent
        public static void hold(TickEvent.PlayerTickEvent event) {
            Player player = event.player;
            if (event.phase != TickEvent.Phase.END || player != Minecraft.getInstance().player) return;
            if (!player.hasEffect(ButcherMod.PINNED.get())) {
                anchor = null;
                return;
            }
            if (anchor == null || anchor.distanceToSqr(player.position()) > 64) anchor = player.position();
            player.setPos(anchor.x, Math.min(player.getY(), anchor.y), anchor.z);
            player.setDeltaMovement(0, Math.min(player.getDeltaMovement().y, 0), 0);
        }
    }
}
