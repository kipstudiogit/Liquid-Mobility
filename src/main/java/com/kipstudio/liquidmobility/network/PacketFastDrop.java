// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.network;

import com.kipstudio.liquidmobility.capability.IMobilityData;
import com.kipstudio.liquidmobility.capability.MobilityCapability;
import com.kipstudio.liquidmobility.config.MobilityConfig;
import com.kipstudio.liquidmobility.movement.CommonMovementHandler;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.function.Supplier;

public class PacketFastDrop {
    private final boolean active;

    public PacketFastDrop(boolean active) {
        this.active = active;
    }

    public PacketFastDrop(PacketBuffer buf) {
        this.active = buf.readBoolean();
    }

    public void toBytes(PacketBuffer buf) {
        buf.writeBoolean(active);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayerEntity player = ctx.get().getSender();
            if (player == null || !player.isAlive()) {
                return;
            }

            IMobilityData cap = MobilityCapability.get(player);
            if (cap == null) {
                return;
            }

            // Always accept a stop request, but never trust the client to start
            // fast-drop while grounded, climbing, swimming, or moving upward.
            if (!active) {
                cap.setFastDropping(false);
            } else {
                if (CommonMovementHandler.isMobilityBlocked(player)
                        || cap.getDashTicks() > 0 || cap.getWallDirection() != com.kipstudio.liquidmobility.core.WallDirection.NONE
                        || !MobilityConfig.COMMON.enableFastDrop.get()
                        || player.isOnGround()
                        || player.isInWater()
                        || player.isInLava()
                        || player.isFallFlying()
                        || player.onClimbable()
                        || player.fallDistance >= 2.5F
                        || player.getDeltaMovement().y >= -0.1D) {
                    return;
                }
                cap.setFastDropping(true);
            }

            MobilityNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY.with(() -> player),
                    new PacketSyncMobility(player.getId(), cap)
            );
        });
        ctx.get().setPacketHandled(true);
    }
}
