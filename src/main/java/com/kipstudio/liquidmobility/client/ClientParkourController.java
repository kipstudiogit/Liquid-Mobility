// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.client;

import com.kipstudio.liquidmobility.LiquidMobility;
import com.kipstudio.liquidmobility.capability.IMobilityData;
import com.kipstudio.liquidmobility.capability.MobilityCapability;
import com.kipstudio.liquidmobility.client.ability.AirMobilityAbility;
import com.kipstudio.liquidmobility.client.ability.DashAbility;
import com.kipstudio.liquidmobility.client.ability.IParkourAbility;
import com.kipstudio.liquidmobility.client.ability.QuickTurnController;
import com.kipstudio.liquidmobility.client.ability.SlideAbility;
import com.kipstudio.liquidmobility.client.ability.VaultAbility;
import com.kipstudio.liquidmobility.client.ability.WallRunAbility;
import com.kipstudio.liquidmobility.client.input.ClientInputState;
import com.kipstudio.liquidmobility.client.physics.ClientParkourContext;
import com.kipstudio.liquidmobility.client.physics.FlowMomentumController;
import com.kipstudio.liquidmobility.client.render.CameraEffectsState;
import com.kipstudio.liquidmobility.movement.CommonMovementHandler;
import com.kipstudio.liquidmobility.core.WallDirection;
import com.kipstudio.liquidmobility.network.MobilityNetwork;
import com.kipstudio.liquidmobility.network.PacketFastDrop;
import com.kipstudio.liquidmobility.network.PacketSlideState;
import com.kipstudio.liquidmobility.network.PacketWallState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.util.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.List;

@SuppressWarnings("null")
@Mod.EventBusSubscriber(modid = LiquidMobility.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientParkourController {
    private static final ClientInputState INPUT = new ClientInputState();
    private static final ClientParkourContext CONTEXT = new ClientParkourContext();
    private static final List<IParkourAbility> ABILITIES = Arrays.asList(
            new WallRunAbility(),
            new SlideAbility(),
            new AirMobilityAbility(),
            new DashAbility(),
            new VaultAbility()
    );
    private static boolean loggedMissingCapability;
    private static ClientPlayerEntity lastPlayer;
    private static ClientWorld lastWorld;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player != lastPlayer || mc.level != lastWorld) {
            lastPlayer = player;
            lastWorld = mc.level;
            CONTEXT.reset();
            INPUT.reset(mc);
            resetAbilities();
            CameraEffectsState.reset();
            QuickTurnController.cancel();
            loggedMissingCapability = false;
            if (player != null) {
                CONTEXT.updateGroundHistory(player.isOnGround());
                CONTEXT.setTicksSinceOnGround(player.isOnGround() ? 0 : 999);
            }
        }
        if (player == null) {
            return;
        }

        if (mc.isPaused()) {
            INPUT.reset(mc);
            return;
        }
        if (mc.screen != null) {
            suspendMovement(mc, player);
            return;
        }

        INPUT.sample(mc, player);

        if (INPUT.isRouteVisionJustPressed()) {
            CONTEXT.toggleRouteVision();
            boolean enabled = CONTEXT.isRouteVisionEnabled();
            CameraEffectsState.setRouteVisionActive(enabled);
            player.playSound(SoundEvents.UI_BUTTON_CLICK, 0.35F, enabled ? 1.5F : 1.0F);
        }

        if (!player.isAlive() || CommonMovementHandler.isMobilityBlocked(player)
                || player.isFallFlying()
                || player.isInWater()
                || player.isInLava()
                || player.onClimbable()) {
            suspendMovement(mc, player);
            return;
        }

        if (INPUT.isQuickTurnJustPressed()) {
            QuickTurnController.trigger(player);
        }

        IMobilityData data = MobilityCapability.get(player);
        if (data == null) {
            if (!loggedMissingCapability) {
                loggedMissingCapability = true;
                LiquidMobility.LOGGER.warn("Mobility capability is not attached to client player; parkour ticks skipped.");
            }
            return;
        }

        CONTEXT.beginTick();
        for (IParkourAbility ability : ABILITIES) {
            ability.tick(player, data, INPUT, CONTEXT);
        }

        FlowMomentumController.tick(player, data, INPUT, CONTEXT);
        CONTEXT.updateGroundHistory(player.isOnGround());
    }

    private static void resetAbilities() {
        for (IParkourAbility ability : ABILITIES) {
            ability.reset();
        }
    }

    private static void suspendMovement(Minecraft mc, ClientPlayerEntity player) {
        INPUT.reset(mc);
        IMobilityData data = MobilityCapability.get(player);
        if (data != null) {
            data.setSlideTicks(0);
            data.setWallRunTicks(0);
            data.setWallDirection(WallDirection.NONE);
            data.setFastDropping(false);
        }

        // Clear each previously announced state exactly once. Keep cooldowns intact.
        if (CONTEXT.isSyncedSlideActive()) {
            MobilityNetwork.CHANNEL.sendToServer(new PacketSlideState(false));
            CONTEXT.setSyncedSlideActive(false);
        }
        if (CONTEXT.getSyncedWallDirection() != WallDirection.NONE || CONTEXT.isSyncedWallRunning()) {
            MobilityNetwork.CHANNEL.sendToServer(new PacketWallState(WallDirection.NONE, 0, false));
            CONTEXT.setSyncedWallDirection(WallDirection.NONE);
            CONTEXT.setSyncedWallRunning(false);
        }
        if (CONTEXT.isSyncedFastDropping()) {
            MobilityNetwork.CHANNEL.sendToServer(new PacketFastDrop(false));
            CONTEXT.setSyncedFastDropping(false);
        }
        CONTEXT.setGroundPoundArmed(false);
        CONTEXT.setBHopWindow(0);
        CONTEXT.updateGroundHistory(player.isOnGround());
        CONTEXT.setTicksSinceOnGround(player.isOnGround() ? 0 : 999);
        if (player.isOnGround()) {
            CONTEXT.setLastJumpedWall(WallDirection.NONE);
        }
        CONTEXT.resetAirFallDistance();
        resetAbilities();
        CameraEffectsState.reset();
        QuickTurnController.cancel();
    }
}
