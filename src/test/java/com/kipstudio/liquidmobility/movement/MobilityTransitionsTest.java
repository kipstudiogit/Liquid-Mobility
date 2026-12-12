// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.movement;

import com.kipstudio.liquidmobility.capability.MobilityData;
import com.kipstudio.liquidmobility.core.WallDirection;
import org.junit.Test;
import static org.junit.Assert.*;

public class MobilityTransitionsTest {
    @Test
    public void dashClearsContactButPreservesCooldownsAndAirJump() {
        MobilityData data = new MobilityData();
        data.setSlideTicks(10);
        data.setWallRunTicks(8);
        data.setWallDirection(WallDirection.LEFT);
        data.setFastDropping(true);
        data.setSlideKickCooldown(15);
        data.setDashCooldown(80);
        data.setDoubleJumped(true);
        MobilityTransitions.beginDash(data);
        assertEquals(0, data.getSlideTicks());
        assertEquals(0, data.getWallRunTicks());
        assertEquals(WallDirection.NONE, data.getWallDirection());
        assertFalse(data.isFastDropping());
        assertEquals(15, data.getSlideKickCooldown());
        assertEquals(80, data.getDashCooldown());
        assertTrue(data.hasDoubleJumped());
    }

    @Test
    public void explicitJumpEndsDashAnimationNotCooldown() {
        MobilityData data = new MobilityData();
        data.setDashTicks(10);
        data.setDashCooldown(80);
        MobilityTransitions.finishJump(data);
        assertEquals(0, data.getDashTicks());
        assertEquals(80, data.getDashCooldown());
    }
}
