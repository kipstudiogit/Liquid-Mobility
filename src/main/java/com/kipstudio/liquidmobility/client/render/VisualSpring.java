// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.client.render;

/** Exact solution of a unit-mass underdamped spring, independent of frame subdivision. */
public final class VisualSpring {
    private final double decay;
    private final double frequency;
    private float position;
    private float velocity;

    public VisualSpring(double stiffness, double damping) {
        decay = damping * 0.5D;
        frequency = Math.sqrt(stiffness - decay * decay);
        if (!(frequency > 0.0D)) {
            throw new IllegalArgumentException("Expected an underdamped spring");
        }
    }

    public void impulse(float amount) {
        velocity += amount;
    }

    public void step(float dt) {
        if (!(dt > 0.0F)) return;
        double a = position;
        double b = (velocity + decay * a) / frequency;
        double sin = Math.sin(frequency * dt);
        double cos = Math.cos(frequency * dt);
        double envelope = Math.exp(-decay * dt);
        double displacement = a * cos + b * sin;
        position = (float) (envelope * displacement);
        velocity = (float) (envelope * (frequency * (-a * sin + b * cos) - decay * displacement));
        if (Math.abs(position) < 0.0001F && Math.abs(velocity) < 0.001F) reset();
    }

    public float getPosition() { return position; }
    public float getVelocity() { return velocity; }

    public void reset() {
        position = 0.0F;
        velocity = 0.0F;
    }
}
