// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.movement;

import com.kipstudio.liquidmobility.capability.IMobilityData;
import com.kipstudio.liquidmobility.core.WallDirection;

/** Shared transient-state transitions. Never reset ability cooldowns here. */
public final class MobilityTransitions {
    private MobilityTransitions() {}

    public static void beginDash(IMobilityData data) {
        clearContact(data);
    }

    public static void finishJump(IMobilityData data) {
        clearContact(data);
        data.setDashTicks(0);
    }

    private static void clearContact(IMobilityData data) {
        data.setSlideTicks(0);
        data.setWallRunTicks(0);
        data.setWallDirection(WallDirection.NONE);
        data.setFastDropping(false);
    }
}
