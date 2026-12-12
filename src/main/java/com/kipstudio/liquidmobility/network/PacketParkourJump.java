// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.network;

import com.kipstudio.liquidmobility.capability.IMobilityData;
import com.kipstudio.liquidmobility.capability.MobilityCapability;
import com.kipstudio.liquidmobility.config.MobilityConfig;
import com.kipstudio.liquidmobility.core.JumpActionType;
import com.kipstudio.liquidmobility.core.WallDirection;
import com.kipstudio.liquidmobility.movement.CommonMovementHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.function.Supplier;

public class PacketParkourJump {
    private static final double WALL_CHECK_DISTANCE = 0.7D;

    private final JumpActionType actionType;

    public PacketParkourJump(JumpActionType actionType) {
        this.actionType = actionType;
    }

    public PacketParkourJump(PacketBuffer buf) {
        this.actionType = JumpActionType.fromId(buf.readByte());
    }

    public void toBytes(PacketBuffer buf) {
        buf.writeByte(actionType.getId());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayerEntity player = ctx.get().getSender();
            if (player == null || !player.isAlive() || CommonMovementHandler.isMobilityBlocked(player)
                    || player.isInWater() || player.isInLava() || player.isFallFlying() || player.onClimbable()) {
                return;
            }

            IMobilityData cap = MobilityCapability.get(player);
            if (cap == null) {
                return;
            }

            switch (actionType) {
                case DOUBLE_JUMP:
                    if (MobilityConfig.COMMON.enableDoubleJump.get()
                            && !player.isOnGround()
                            && !cap.hasDoubleJumped()) {
                        cap.setDoubleJumped(true);
                        cap.setFastDropping(false);
                        player.fallDistance = 0.0F;
                    }
                    break;

                case COYOTE_JUMP:
                    // A coyote jump is only valid immediately after leaving a
                    // ledge, before significant downward movement has begun.
                    if (!player.isOnGround()
                            && !cap.hasCoyoteJumped()
                            && player.fallDistance < 2.5F
                            && player.getDeltaMovement().y < 0.1D
                            && player.getDeltaMovement().y > -0.65D) {
                        cap.setCoyoteJumped(true);
                        cap.setFastDropping(false);
                        player.fallDistance = 0.0F;
                    }
                    break;

                case WALL_JUMP:
                    // Only accept a wall jump from a wall state that was
                    // previously validated against real server-side collision.
                    if (MobilityConfig.COMMON.enableWallRun.get()
                            && !player.isOnGround()
                            && cap.getWallDirection() != WallDirection.NONE) {
                        cap.setWallRunTicks(0);
                        cap.setWallDirection(WallDirection.NONE);
                        cap.setDoubleJumped(false);
                        cap.setFastDropping(false);
                        player.fallDistance = 0.0F;
                    }
                    break;

                case SLIDE_JUMP:
                    if (MobilityConfig.COMMON.enableSlide.get() && cap.getSlideTicks() > 0) {
                        cap.setSlideTicks(0);
                        player.fallDistance = 0.0F;
                    }
                    break;

                case VAULT:
                    if (MobilityConfig.COMMON.enableVault.get() && canVault(player)) {
                        cap.setWallRunTicks(0);
                        cap.setWallDirection(WallDirection.NONE);
                        player.fallDistance = 0.0F;
                    }
                    break;
            }

            MobilityNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY.with(() -> player),
                    new PacketSyncMobility(player.getId(), cap)
            );
        });
        ctx.get().setPacketHandled(true);
    }

    private static boolean canVault(ServerPlayerEntity player) {
        Vector3d motion = player.getDeltaMovement();
        double horizontalSq = motion.x * motion.x + motion.z * motion.z;

        if (player.isOnGround()) {
            if (horizontalSq < MobilityConfig.COMMON.vaultMinHorizontalSpeed.get()
                    * MobilityConfig.COMMON.vaultMinHorizontalSpeed.get()
                    && !player.horizontalCollision) {
                return false;
            }

            double dirX;
            double dirZ;
            if (horizontalSq >= 0.0025D) {
                double length = Math.sqrt(horizontalSq);
                dirX = motion.x / length;
                dirZ = motion.z / length;
            } else {
                float yawRad = player.yRot * ((float) Math.PI / 180.0F);
                dirX = -Math.sin(yawRad);
                dirZ = Math.cos(yawRad);
            }

            return hasStepObstacleAt(player, dirX, dirZ, 0.85D)
                    || hasStepObstacleAt(player, dirX, dirZ, 1.25D);
        }

        if (!player.horizontalCollision) {
            return false;
        }

        float yawRad = player.yRot * ((float) Math.PI / 180.0F);
        double dirX = -Math.sin(yawRad);
        double dirZ = Math.cos(yawRad);
        BlockPos chestPos = new BlockPos(
                player.getX() + dirX * WALL_CHECK_DISTANCE,
                player.getY() + 0.8D,
                player.getZ() + dirZ * WALL_CHECK_DISTANCE
        );
        BlockPos headPos = new BlockPos(
                player.getX() + dirX * WALL_CHECK_DISTANCE,
                player.getY() + 1.9D,
                player.getZ() + dirZ * WALL_CHECK_DISTANCE
        );
        return hasCollision(chestPos, player) && !hasCollision(headPos, player);
    }

    private static boolean hasStepObstacleAt(ServerPlayerEntity player, double dirX, double dirZ, double distance) {
        BlockPos frontPos = new BlockPos(
                player.getX() + dirX * distance,
                player.getY() + 0.5D,
                player.getZ() + dirZ * distance
        );
        return hasCollision(frontPos, player)
                && !hasCollision(frontPos.above(1), player)
                && !hasCollision(frontPos.above(2), player);
    }

    private static boolean hasCollision(BlockPos pos, ServerPlayerEntity player) {
        BlockState state = player.level.getBlockState(pos);
        return !state.getCollisionShape(player.level, pos).isEmpty();
    }
}