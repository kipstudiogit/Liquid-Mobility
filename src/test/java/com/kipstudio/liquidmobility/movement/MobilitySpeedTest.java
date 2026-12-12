// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.movement;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class MobilitySpeedTest {
    private static final double EPS = 1.0E-9D;

    @Test
    public void diagonalImpulseUsesVectorMagnitude() {
        double scale = MobilitySpeed.limitScale(0.65D, 0.65D, 0.65D);
        assertEquals(0.65D, Math.hypot(0.65D * scale, 0.65D * scale), EPS);
        assertEquals(1.0D, MobilitySpeed.limitScale(0.0D, 0.0D, 0.65D), EPS);
        assertEquals(1.0D, MobilitySpeed.limitScale(0.2D, 0.1D, 0.65D), EPS);
    }

    @Test
    public void repeatedSteeringCannotExceedCap() {
        double x = 0.2D, z = 0.0D;
        for (int i = 0; i < 1000; i++) {
            double nextX = x + 0.009D, nextZ = z + 0.009D;
            double scale = MobilitySpeed.steeringScale(x, z, nextX, nextZ, 0.45D);
            x = nextX * scale;
            z = nextZ * scale;
        }
        assertEquals(0.45D, Math.hypot(x, z), EPS);
    }

    @Test
    public void fastExternalMomentumIsNotAmplifiedBySteeringOrBhop() {
        double scale = MobilitySpeed.steeringScale(0.9D, 0.0D, 0.95D, 0.1D, 0.45D);
        assertEquals(0.9D, Math.hypot(0.95D * scale, 0.1D * scale), EPS);
        assertEquals(0.9D, MobilitySpeed.boundedBoost(0.9D, 1.25D, 0.55D), EPS);
    }

    @Test
    public void repeatedBunnyHopBoostsSaturate() {
        double speed = 0.28D;
        for (int i = 0; i < 100; i++) {
            speed = MobilitySpeed.boundedBoost(speed, 1.08D, 0.55D);
        }
        assertEquals(0.55D, speed, EPS);
    }
}
