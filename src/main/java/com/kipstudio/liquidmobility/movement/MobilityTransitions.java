// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.movement;

import com.kipstudio.liquidmobility.capability.IMobilityData;
import com.kipstudio.liquidmobility.core.WallDirection;

/** Shared transient-state transitions. Never reset ability cooldowns here. */
public final class MobilityTransitions {
    private static final int VAULT_COOLDOWN_TICKS = 6;

    private MobilityTransitions() {}

    public static void beginDash(IMobilityData data) {
        clearContact(data);
    }

    public static void finishJump(IMobilityData data) {
        clearContact(data);
        data.setDashTicks(0);
    }

    public static void finishVault(IMobilityData data) {
        finishJump(data);
        data.setVaultCooldown(VAULT_COOLDOWN_TICKS);
    }

    public static boolean isForwardTarget(double lookX, double lookZ, double targetX, double targetZ) {
        double targetSq = targetX * targetX + targetZ * targetZ;
        double lookSq = lookX * lookX + lookZ * lookZ;
        return targetSq <= 0.0001D || lookSq <= 0.0001D
                || (lookX * targetX + lookZ * targetZ) / Math.sqrt(targetSq * lookSq) >= -0.15D;
    }

    private static void clearContact(IMobilityData data) {
        data.setSlideTicks(0);
        data.setWallRunTicks(0);
        data.setWallDirection(WallDirection.NONE);
        data.setFastDropping(false);
    }
}
