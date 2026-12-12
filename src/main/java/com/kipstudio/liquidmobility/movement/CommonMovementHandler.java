// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.movement;

import com.kipstudio.liquidmobility.LiquidMobility;
import com.kipstudio.liquidmobility.capability.IMobilityData;
import com.kipstudio.liquidmobility.capability.MobilityCapability;
import com.kipstudio.liquidmobility.config.MobilityConfig;
import com.kipstudio.liquidmobility.core.WallDirection;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import com.kipstudio.liquidmobility.network.MobilityNetwork;
import com.kipstudio.liquidmobility.network.PacketSyncMobility;
import com.kipstudio.liquidmobility.network.PacketWallState;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LiquidMobility.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CommonMovementHandler {
    public static boolean isMobilityBlocked(PlayerEntity player) {
        if (player.isSpectator() || player.abilities.flying) {
            return true;
        }
        return player.isCreative() && !MobilityConfig.COMMON.allowInCreativeWhenNotFlying.get();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        PlayerEntity player = event.player;
        IMobilityData cap = MobilityCapability.get(player);
        if (cap == null) {
            return;
        }

        int before = visibleState(cap);
        boolean server = player instanceof ServerPlayerEntity;
        if (isMobilityBlocked(player) || !player.isAlive()) {
            cap.resetAll();
            syncObservers(player, cap, before);
            return;
        }

        boolean wasWallRunning = cap.getWallRunTicks() > 0;
        cap.tick();

        if (player.isInWater() || player.isInLava() || player.isFallFlying() || player.onClimbable()) {
            cap.setSlideTicks(0);
            cap.setDashTicks(0);
            cap.setWallRunTicks(0);
            cap.setWallDirection(WallDirection.NONE);
            cap.setFastDropping(false);
            cap.setGroundPoundWindowTicks(0);
            cap.setTicksSinceGrounded(Integer.MAX_VALUE);
            syncObservers(player, cap, before);
            return;
        }

        if (server) {
            if (!MobilityConfig.COMMON.enableSlide.get()) {
                cap.setSlideTicks(0);
            }
            if (!MobilityConfig.COMMON.enableFastDrop.get()) {
                cap.setFastDropping(false);
                cap.setGroundPoundWindowTicks(0);
            }
            if (cap.getWallDirection() != WallDirection.NONE) {
                boolean expired = wasWallRunning && cap.getWallRunTicks() == 0;
                if (expired || player.isOnGround() || !MobilityConfig.COMMON.enableWallRun.get()
                        || !PacketWallState.hasWallInDirection(player, cap.getWallDirection())) {
                    cap.setWallDirection(WallDirection.NONE);
                    cap.setWallRunTicks(0);
                } else if (cap.getWallRunTicks() > 0 || player.isCrouching()) {
                    // Revalidate contact every server tick, not only on the start packet.
                    player.fallDistance = 0.0F;
                }
            }
        }

        if (player.isOnGround() && player.getDeltaMovement().y <= 0.0D) {
            cap.setDoubleJumped(false);
            cap.setCoyoteJumped(false);
            cap.setTicksSinceGrounded(0);

            if (cap.getWallDirection() != WallDirection.NONE || cap.getWallRunTicks() > 0) {
                cap.setWallDirection(WallDirection.NONE);
                cap.setWallRunTicks(0);
            }
            if (!player.level.isClientSide && cap.isFastDropping()) {
                cap.setFastDropping(false);
            }
        }
        syncObservers(player, cap, before);
    }

    private static int visibleState(IMobilityData cap) {
        int flags = cap.getWallDirection().getId();
        if (cap.getWallRunTicks() > 0) flags |= 1 << 2;
        if (cap.getSlideTicks() > 0) flags |= 1 << 3;
        if (cap.getDashTicks() > 0) flags |= 1 << 4;
        if (cap.isFastDropping()) flags |= 1 << 5;
        if (cap.hasDoubleJumped()) flags |= 1 << 6;
        return flags;
    }

    private static void syncObservers(PlayerEntity player, IMobilityData cap, int before) {
        if (!(player instanceof ServerPlayerEntity)) {
            return;
        }
        // Immediate transitions plus a low-frequency snapshot repair stale observer state.
        // Do not overwrite the local player's predicted abilities with delayed snapshots.
        if (before != visibleState(cap) || player.tickCount % 20 == 0) {
            MobilityNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY.with(() -> player),
                    new PacketSyncMobility(player.getId(), cap)
            );
        }
    }
}
