// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.client;

import com.kipstudio.liquidmobility.capability.IMobilityData;
import com.kipstudio.liquidmobility.capability.MobilityCapability;
import com.kipstudio.liquidmobility.network.PacketSyncMobility;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

public class ClientMobilitySync {
    public static void apply(PacketSyncMobility packet) {
        ClientWorld level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        Entity entity = level.getEntity(packet.getEntityId());
        if (!(entity instanceof PlayerEntity)) {
            return;
        }

        IMobilityData cap = MobilityCapability.get((PlayerEntity) entity);
        if (cap != null) {
            // Action confirmations can arrive after the owner has already
            // started another ability. Never rewind predicted movement state.
            if (entity == Minecraft.getInstance().player && !packet.shouldResetOwner()) {
                cap.setSlideKickCooldown(Math.max(cap.getSlideKickCooldown(), packet.getSlideKickCooldown()));
                cap.setGroundPoundCooldown(Math.max(cap.getGroundPoundCooldown(), packet.getGroundPoundCooldown()));
                cap.setDashCooldown(Math.max(cap.getDashCooldown(), packet.getDashCooldown()));
                return;
            }

            // Remote players and explicit login/respawn/dimension snapshots
            // receive the complete server state.
            cap.setDoubleJumped(packet.isDoubleJumped());
            cap.setSlideTicks(packet.getSlideTicks());
            cap.setDashCooldown(packet.getDashCooldown());
            cap.setDashTicks(packet.getDashTicks());
            cap.setWallRunTicks(packet.getWallRunTicks());
            cap.setWallDirection(packet.getWallDirection());
            cap.setFastDropping(packet.isFastDropping());
            cap.setSlideKickCooldown(packet.getSlideKickCooldown());
            cap.setGroundPoundCooldown(packet.getGroundPoundCooldown());
        }
    }
}
