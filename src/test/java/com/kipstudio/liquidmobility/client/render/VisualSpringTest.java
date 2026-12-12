// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.client.render;

import org.junit.Test;
import static org.junit.Assert.*;

public class VisualSpringTest {
    @Test
    public void springIsIndependentOfFrameSubdivision() {
        VisualSpring fast = new VisualSpring(240, 22);
        VisualSpring slow = new VisualSpring(240, 22);
        fast.impulse(180);
        slow.impulse(180);
        for (int i = 0; i < 24; i++) fast.step(1.0F / 144.0F);
        for (int i = 0; i < 5; i++) slow.step(1.0F / 30.0F);
        assertEquals(fast.getPosition(), slow.getPosition(), 0.0001F);
        assertEquals(fast.getVelocity(), slow.getVelocity(), 0.0001F);
    }

    @Test
    public void springSettlesAndResetClearsVelocity() {
        VisualSpring spring = new VisualSpring(210, 19);
        spring.impulse(6);
        for (int i = 0; i < 30; i++) spring.step(0.1F);
        assertEquals(0.0F, spring.getPosition(), 0.001F);
        spring.impulse(8);
        spring.step(0.05F);
        spring.reset();
        assertEquals(0.0F, spring.getPosition(), 0.0F);
        assertEquals(0.0F, spring.getVelocity(), 0.0F);
    }

    @Test
    public void zeroDeltaFreezesSpring() {
        VisualSpring spring = new VisualSpring(220, 20);
        spring.impulse(5);
        spring.step(0.016F);
        float pos = spring.getPosition(), vel = spring.getVelocity();
        spring.step(0.0F);
        assertEquals(pos, spring.getPosition(), 0.0F);
        assertEquals(vel, spring.getVelocity(), 0.0F);
    }
}
