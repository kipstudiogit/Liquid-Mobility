// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.network;

import com.kipstudio.liquidmobility.capability.IMobilityData;
import com.kipstudio.liquidmobility.capability.MobilityCapability;
import com.kipstudio.liquidmobility.config.MobilityConfig;
import com.kipstudio.liquidmobility.core.WallDirection;
import com.kipstudio.liquidmobility.movement.CommonMovementHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.function.Supplier;

public class PacketWallState {
    private static final double WALL_CHECK_DISTANCE = 0.7D;

    private final WallDirection direction;
    private final int wallRunTicks;
    private final boolean clinging;

    public PacketWallState(WallDirection direction, int wallRunTicks, boolean clinging) {
        this.direction = direction;
        this.wallRunTicks = wallRunTicks;
        this.clinging = clinging;
    }

    public PacketWallState(PacketBuffer buf) {
        this.direction = WallDirection.fromId(buf.readByte());
        this.wallRunTicks = buf.readVarInt();
        this.clinging = buf.readBoolean();
    }

    public void toBytes(PacketBuffer buf) {
        buf.writeByte(direction.getId());
        buf.writeVarInt(wallRunTicks);
        buf.writeBoolean(clinging);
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

            boolean allowed = !CommonMovementHandler.isMobilityBlocked(player)
                    && cap.getDashTicks() == 0
                    && MobilityConfig.COMMON.enableWallRun.get()
                    && !player.isOnGround()
                    && !player.isInWater()
                    && !player.isInLava()
                    && !player.isFallFlying()
                    && !player.onClimbable()
                    && direction != WallDirection.NONE
                    && hasWallInDirection(player, direction);

            int maxDuration = direction == WallDirection.FRONT
                    ? MobilityConfig.COMMON.wallClimbDurationTicks.get()
                    : MobilityConfig.COMMON.wallRunHorizontalDurationTicks.get();
            int clampedTicks = allowed
                    ? Math.max(0, Math.min(wallRunTicks, maxDuration))
                    : 0;
            boolean acceptedCling = allowed && clinging && clampedTicks == 0;
            WallDirection acceptedDirection = allowed && (clampedTicks > 0 || acceptedCling)
                    ? direction : WallDirection.NONE;
            // Duplicate start packets cannot extend a running timer.
            if (acceptedDirection == cap.getWallDirection() && cap.getWallRunTicks() > 0 && clampedTicks > 0) {
                clampedTicks = Math.min(clampedTicks, cap.getWallRunTicks());
            }

            cap.setWallDirection(acceptedDirection);
            cap.setWallRunTicks(clampedTicks);

            // Fall protection is granted only after the server independently
            // confirms collision with the claimed wall.
            if (allowed && (clampedTicks > 0 || acceptedCling)) {
                player.fallDistance = 0.0F;
                cap.setFastDropping(false);
            }

            MobilityNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY.with(() -> player),
                    new PacketSyncMobility(player.getId(), cap)
            );
        });
        ctx.get().setPacketHandled(true);
    }

    public static boolean hasWallNearby(ServerPlayerEntity player) {
        return hasWallInDirection(player, WallDirection.LEFT)
                || hasWallInDirection(player, WallDirection.RIGHT)
                || hasWallInDirection(player, WallDirection.FRONT);
    }

    public static boolean hasWallInDirection(PlayerEntity player, WallDirection direction) {
        float yawRad = player.yRot * ((float) Math.PI / 180.0F);
        double offsetX;
        double offsetZ;

        switch (direction) {
            case LEFT:
                offsetX = Math.cos(yawRad) * WALL_CHECK_DISTANCE;
                offsetZ = Math.sin(yawRad) * WALL_CHECK_DISTANCE;
                break;
            case RIGHT:
                offsetX = -Math.cos(yawRad) * WALL_CHECK_DISTANCE;
                offsetZ = -Math.sin(yawRad) * WALL_CHECK_DISTANCE;
                break;
            case FRONT:
                offsetX = -Math.sin(yawRad) * WALL_CHECK_DISTANCE;
                offsetZ = Math.cos(yawRad) * WALL_CHECK_DISTANCE;
                break;
            default:
                return false;
        }

        BlockPos pos = new BlockPos(
                player.getX() + offsetX,
                player.getY() + 1.0D,
                player.getZ() + offsetZ
        );
        BlockState state = player.level.getBlockState(pos);
        return !state.getCollisionShape(player.level, pos).isEmpty();
    }
}
