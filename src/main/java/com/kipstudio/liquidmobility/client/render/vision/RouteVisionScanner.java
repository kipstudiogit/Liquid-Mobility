// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.client.render.vision;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public final class RouteVisionScanner {
    private static final int MAX_HIGHLIGHTS = 48;

    private RouteVisionScanner() {
    }

    public static List<RouteHighlight> scan(PlayerEntity player, int range) {
        // Keep only the closest highlights; the farthest retained entry is at the head.
        PriorityQueue<RouteHighlight> candidates = new PriorityQueue<>(
                MAX_HIGHLIGHTS, Comparator.comparingDouble(RouteHighlight::getDistanceSq).reversed());
        World level = player.level;
        BlockPos origin = player.blockPosition();
        Vector3d look = player.getLookAngle();
        Vector3d eyePos = new Vector3d(player.getX(), player.getY() + 1.5D, player.getZ());

        int r = Math.max(4, Math.min(range, 24));
        int radiusSq = r * r;
        BlockPos.Mutable cursor = new BlockPos.Mutable();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > radiusSq) {
                    continue;
                }
                for (int dy = -4; dy <= 4; dy++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);

                    double toX = (cursor.getX() + 0.5D) - eyePos.x;
                    double toY = (cursor.getY() + 0.5D) - eyePos.y;
                    double toZ = (cursor.getZ() + 0.5D) - eyePos.z;
                    double distSq = toX * toX + toY * toY + toZ * toZ;
                    if (distSq < 1.2D || distSq > radiusSq
                            || (candidates.size() == MAX_HIGHLIGHTS && distSq >= candidates.peek().getDistanceSq())) {
                        continue;
                    }
                    // Equivalent to normalized dot >= 0.25, without a square root.
                    double projection = toX * look.x + toY * look.y + toZ * look.z;
                    if (projection < 0.0D || projection * projection < distSq * 0.0625D
                            || cursor.getY() < 0 || cursor.getY() >= level.getHeight()
                            || !level.hasChunkAt(cursor)) {
                        continue;
                    }

                    BlockState state = level.getBlockState(cursor);
                    // Outside ledge/wall heights, only soft cushions can qualify.
                    if ((dy < 0 || dy > 3) && !isSoftCushion(state)) {
                        continue;
                    }
                    if (state.getCollisionShape(level, cursor).isEmpty()) {
                        continue;
                    }

                    if (isSoftCushion(state) && isPassable(level, cursor.above())) {
                        retain(candidates, new RouteHighlight(
                                new AxisAlignedBB(
                                        cursor.getX() + 0.02D,
                                        cursor.getY() + 0.94D,
                                        cursor.getZ() + 0.02D,
                                        cursor.getX() + 0.98D,
                                        cursor.getY() + 1.02D,
                                        cursor.getZ() + 0.98D
                                ),
                                RouteHighlight.Category.SOFT_CUSHION,
                                distSq
                        ));
                        continue;
                    }

                    if (dy == 0
                            && isPassable(level, cursor.above(1))
                            && isPassable(level, cursor.above(2))
                            && !isPassable(level, cursor.below())
                            && hasExposedSide(level, cursor)) {
                        retain(candidates, new RouteHighlight(
                                new AxisAlignedBB(
                                        cursor.getX(),
                                        cursor.getY() + 0.88D,
                                        cursor.getZ(),
                                        cursor.getX() + 1.0D,
                                        cursor.getY() + 1.01D,
                                        cursor.getZ() + 1.0D
                                ),
                                RouteHighlight.Category.VAULT_LEDGE,
                                distSq
                        ));
                        continue;
                    }

                    if (dy >= 1 && dy <= 3
                            && isPassable(level, cursor.above(1))
                            && isPassable(level, cursor.above(2))
                            && hasExposedSide(level, cursor)) {
                        retain(candidates, new RouteHighlight(
                                new AxisAlignedBB(
                                        cursor.getX(),
                                        cursor.getY() + 0.88D,
                                        cursor.getZ(),
                                        cursor.getX() + 1.0D,
                                        cursor.getY() + 1.01D,
                                        cursor.getZ() + 1.0D
                                ),
                                RouteHighlight.Category.CLIMB_LEDGE,
                                distSq
                        ));
                        continue;
                    }

                    if (dy == 1
                            && !isPassable(level, cursor.below())
                            && !isPassable(level, cursor.above())
                            && hasExposedSide(level, cursor)) {
                        retain(candidates, new RouteHighlight(
                                new AxisAlignedBB(
                                        cursor.getX() - 0.005D,
                                        cursor.getY(),
                                        cursor.getZ() - 0.005D,
                                        cursor.getX() + 1.005D,
                                        cursor.getY() + 1.0D,
                                        cursor.getZ() + 1.005D
                                ),
                                RouteHighlight.Category.WALL_RUN,
                                distSq
                        ));
                    }
                }
            }
        }

        List<RouteHighlight> result = new ArrayList<>(candidates);
        result.sort(Comparator.comparingDouble(RouteHighlight::getDistanceSq));
        return result;
    }

    private static void retain(PriorityQueue<RouteHighlight> candidates, RouteHighlight highlight) {
        if (candidates.size() == MAX_HIGHLIGHTS) {
            candidates.poll();
        }
        candidates.add(highlight);
    }

    private static boolean hasExposedSide(World level, BlockPos pos) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (dir != null && isPassable(level, pos.relative(dir))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPassable(World level, @Nullable BlockPos pos) {
        if (pos == null) {
            return true;
        }
        // An unloaded neighbour is unknown, not an exposed/passable side.
        if (pos.getY() < 0 || pos.getY() >= level.getHeight() || !level.hasChunkAt(pos)) {
            return false;
        }
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static boolean isSoftCushion(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.HAY_BLOCK
                || block == Blocks.SLIME_BLOCK
                || state.getMaterial() == Material.WOOL;
    }
}
