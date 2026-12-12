// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.capability;

import com.kipstudio.liquidmobility.core.JumpActionType;
import com.kipstudio.liquidmobility.core.WallDirection;
import org.junit.Test;

import static org.junit.Assert.*;

public class MobilityDataTest {
    @Test
    public void freshAirborneStateDoesNotGrantCoyoteWindow() {
        MobilityData data = new MobilityData();
        assertEquals(Integer.MAX_VALUE, data.getTicksSinceGrounded());
        data.tick();
        assertEquals(Integer.MAX_VALUE, data.getTicksSinceGrounded());
        data.setTicksSinceGrounded(0);
        data.tick();
        assertEquals(1, data.getTicksSinceGrounded());
    }

    @Test
    public void activeTimersAndCooldownsExpireWithoutUnderflow() {
        MobilityData data = new MobilityData();
        data.setSlideTicks(2);
        data.setSlideKickCooldown(2);
        data.setDashCooldown(2);
        data.setDashTicks(2);
        data.setWallRunTicks(2);
        data.setGroundPoundCooldown(2);
        data.setGroundPoundWindowTicks(2);
        data.tick();
        assertEquals(1, data.getWallRunTicks());
        assertEquals(1, data.getGroundPoundWindowTicks());
        data.tick();
        data.tick();
        assertEquals(0, data.getSlideTicks());
        assertEquals(0, data.getSlideKickCooldown());
        assertEquals(0, data.getDashCooldown());
        assertEquals(0, data.getDashTicks());
        assertEquals(0, data.getWallRunTicks());
        assertEquals(0, data.getGroundPoundCooldown());
        assertEquals(0, data.getGroundPoundWindowTicks());
    }

    @Test
    public void resetClearsTransientState() {
        MobilityData data = new MobilityData();
        data.setDoubleJumped(true);
        data.setCoyoteJumped(true);
        data.setTicksSinceGrounded(1);
        data.setWallDirection(WallDirection.LEFT);
        data.setWallRunTicks(12);
        data.setFastDropping(true);
        data.setSlideTicks(5);
        data.setSlideKickCooldown(5);
        data.setDashCooldown(5);
        data.setDashTicks(5);
        data.setGroundPoundCooldown(5);
        data.setGroundPoundWindowTicks(5);
        data.resetAll();
        assertFalse(data.hasDoubleJumped());
        assertFalse(data.hasCoyoteJumped());
        assertFalse(data.isFastDropping());
        assertEquals(Integer.MAX_VALUE, data.getTicksSinceGrounded());
        assertEquals(WallDirection.NONE, data.getWallDirection());
        assertEquals(0, data.getWallRunTicks());
        assertEquals(0, data.getSlideTicks());
        assertEquals(0, data.getSlideKickCooldown());
        assertEquals(0, data.getDashCooldown());
        assertEquals(0, data.getDashTicks());
        assertEquals(0, data.getGroundPoundCooldown());
        assertEquals(0, data.getGroundPoundWindowTicks());
    }

    @Test
    public void jumpPacketIdsAreValidated() {
        for (JumpActionType type : JumpActionType.values()) {
            assertTrue(JumpActionType.isValidId(type.getId()));
            assertEquals(type, JumpActionType.fromId(type.getId()));
        }
        assertFalse(JumpActionType.isValidId((byte) -1));
        assertFalse(JumpActionType.isValidId((byte) 127));
    }
}
