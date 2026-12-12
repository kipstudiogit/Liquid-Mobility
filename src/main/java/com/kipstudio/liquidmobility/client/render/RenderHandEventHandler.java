// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.client.render;

import com.kipstudio.liquidmobility.LiquidMobility;
import com.kipstudio.liquidmobility.config.MobilityConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.settings.PointOfView;
import net.minecraftforge.event.TickEvent;
import com.kipstudio.liquidmobility.movement.CommonMovementHandler;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LiquidMobility.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class RenderHandEventHandler {
    private static final HandMotionAnimator ANIMATOR = new HandMotionAnimator();

    private static PlayerEntity lastPlayer;

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        PlayerEntity player = mc.player;
        if (player != lastPlayer) {
            ANIMATOR.reset();
            lastPlayer = player;
        }
        if (player == null || !player.isAlive() || CommonMovementHandler.isMobilityBlocked(player)
                || !MobilityConfig.CLIENT.enableHandAnimations.get()
                || mc.options.getCameraType() != PointOfView.FIRST_PERSON) {
            ANIMATOR.reset();
            CameraEffectsState.consumeHandLandingDip();
        } else if (mc.isPaused()) {
            ANIMATOR.pause();
        } else {
            ANIMATOR.updateFrame(player);
        }
    }

    @SubscribeEvent
    public static void onHandRender(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        PlayerEntity player = mc.player;
        if (player == null || !player.isAlive() || CommonMovementHandler.isMobilityBlocked(player)
                || !MobilityConfig.CLIENT.enableHandAnimations.get()
                || mc.options.getCameraType() != PointOfView.FIRST_PERSON) {
            return;
        }

        ANIMATOR.applyToHand(event.getMatrixStack(), event.getHand());
    }
}
