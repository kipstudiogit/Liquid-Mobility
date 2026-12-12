// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.movement;

/** Pure horizontal speed calculations; speeds are in blocks per tick. */
public final class MobilitySpeed {
    private MobilitySpeed() {}

    public static double limitScale(double x, double z, double limit) {
        double speed = Math.hypot(x, z);
        return speed > limit && speed > 0.0D ? limit / speed : 1.0D;
    }

    public static double steeringScale(double oldX, double oldZ, double nextX, double nextZ, double limit) {
        return limitScale(nextX, nextZ, Math.max(limit, Math.hypot(oldX, oldZ)));
    }

    public static double boundedBoost(double current, double multiplier, double limit) {
        return Math.max(current, Math.min(limit, current * multiplier));
    }
}
