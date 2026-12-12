// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.client.render;

import com.kipstudio.liquidmobility.LiquidMobility;
import com.kipstudio.liquidmobility.config.MobilityConfig;
import com.kipstudio.liquidmobility.core.WallDirection;
import com.kipstudio.liquidmobility.movement.CommonMovementHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.settings.PointOfView;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LiquidMobility.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CameraEventHandler {
    private static final FrameDeltaTracker FRAME_DELTA = new FrameDeltaTracker();
    private static final VisualSpring LANDING = new VisualSpring(240.0D, 22.0D);
    private static PlayerEntity lastPlayer;
    private static ClientWorld lastWorld;
    private static float frameDt;
    private static boolean cameraUpdated;
    private static boolean fovUpdated;
    private static double timeSec;

    private static float currentRoll;
    private static float currentPitchOffset;
    private static float currentFovOffset;

    private static boolean wasOnGround = true;
    private static float peakAirFallDistance;

    private static void reset(PlayerEntity player) {
        FRAME_DELTA.reset();
        LANDING.reset();
        currentRoll = currentPitchOffset = currentFovOffset = 0.0F;
        peakAirFallDistance = 0.0F;
        wasOnGround = player == null || player.isOnGround();
        timeSec = 0.0D;
        frameDt = 0.0F;
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase == TickEvent.Phase.START) {
            if (mc.player != lastPlayer || mc.level != lastWorld) {
                lastPlayer = mc.player;
                lastWorld = mc.level;
                reset(mc.player);
            }
            cameraUpdated = fovUpdated = false;
            if (mc.player == null || mc.isPaused()) {
                FRAME_DELTA.reset();
                frameDt = 0.0F;
            } else {
                frameDt = FRAME_DELTA.sampleDeltaSeconds();
                timeSec += frameDt;
            }
        } else if (mc.player != null && !mc.isPaused()) {
            CameraEffectsState.tickImpulses(frameDt);
        }
    }

    @SubscribeEvent
    public static void onCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        Minecraft mc = Minecraft.getInstance();
        PlayerEntity player = mc.player;
        if (player == null || !player.isAlive() || CommonMovementHandler.isMobilityBlocked(player)
                || mc.options.getCameraType() != PointOfView.FIRST_PERSON) {
            currentRoll = currentPitchOffset = 0.0F;
            LANDING.reset();
            peakAirFallDistance = 0.0F;
            wasOnGround = player == null || player.isOnGround();
            CameraEffectsState.consumeCameraLandingDip();
            return;
        }

        float dt = cameraUpdated ? 0.0F : frameDt;
        cameraUpdated = true;

        float targetRoll = 0.0F;
        if (MobilityConfig.CLIENT.enableCameraRoll.get()) {
            WallDirection wall = CameraEffectsState.getActiveWallDirection();
            if (wall == WallDirection.LEFT) {
                targetRoll = -MobilityConfig.CLIENT.wallRunCameraRoll.get().floatValue();
            } else if (wall == WallDirection.RIGHT) {
                targetRoll = MobilityConfig.CLIENT.wallRunCameraRoll.get().floatValue();
            } else if (wall == WallDirection.FRONT) {
                targetRoll = (float) Math.sin(timeSec * 14.0D) * 2.4F;
            } else if (CameraEffectsState.isSliding()) {
                targetRoll = -4.2F;
            } else if (!player.isOnGround() && !CommonMovementHandler.isMobilityBlocked(player)) {
                float strafe = mc.options.keyLeft.isDown() ? 1.0F : (mc.options.keyRight.isDown() ? -1.0F : 0.0F);
                targetRoll = strafe * -MobilityConfig.CLIENT.airStrafeCameraRoll.get().floatValue();
            }

            float dashImpulse = CameraEffectsState.getDashImpulse();
            if (dashImpulse > 0.01F) {
                targetRoll += CameraEffectsState.getDashStrafeSign() * -4.0F * dashImpulse;
            }
        }
        currentRoll = FrameDeltaTracker.expLerp(currentRoll, targetRoll, 11.0F, dt);
        if (Math.abs(currentRoll) > 0.05F) {
            event.setRoll(event.getRoll() + currentRoll);
        }

        float targetPitchOffset = 0.0F;
        if (MobilityConfig.CLIENT.enableCameraPitch.get()) {
            if (CameraEffectsState.getActiveWallDirection() == WallDirection.FRONT) {
                targetPitchOffset = -15.0F + (float) Math.cos(timeSec * 14.0D) * 1.8F;
            } else if (CameraEffectsState.isFastDropping()) {
                targetPitchOffset = 16.0F;
            } else if (CameraEffectsState.isSliding()) {
                targetPitchOffset = 7.0F;
            }

            if (MobilityConfig.CLIENT.enableDoubleJumpCameraKick.get()) {
                float dj = CameraEffectsState.getDoubleJumpImpulse();
                if (dj > 0.01F) {
                    targetPitchOffset -= MathHelper.sin(dj * (float) Math.PI) * 10.5F;
                }
            }

            float vault = CameraEffectsState.getVaultImpulse();
            if (vault > 0.01F) {
                targetPitchOffset += MathHelper.sin(vault * (float) Math.PI) * 6.0F;
            }

            float dashImpulse = CameraEffectsState.getDashImpulse();
            if (dashImpulse > 0.01F) {
                targetPitchOffset += CameraEffectsState.getDashForwardSign() * 4.5F * dashImpulse;
            }

            float hardLand = CameraEffectsState.getHardLandImpulse();
            if (hardLand > 0.01F) {
                targetPitchOffset += hardLand * 10.0F;
            }
        }
        currentPitchOffset = FrameDeltaTracker.expLerp(currentPitchOffset, targetPitchOffset, 14.0F, dt);

        boolean isOnGround = player.isOnGround();
        if (!isOnGround) {
            if (player.fallDistance > peakAirFallDistance) {
                peakAirFallDistance = player.fallDistance;
            }
        }

        float impactFall = isOnGround ? CameraEffectsState.consumeCameraLandingDip() : 0.0F;
        if (MobilityConfig.CLIENT.enableLandingDip.get() && !CommonMovementHandler.isMobilityBlocked(player)) {
            if (isOnGround && (!wasOnGround || impactFall > 0.0F)) {
                float effectiveFall = Math.max(impactFall, peakAirFallDistance);
                if (effectiveFall > 0.5F) {
                    LANDING.impulse(Math.min(effectiveFall * 38.0F, 180.0F));
                }
                peakAirFallDistance = 0.0F;
            } else if (isOnGround) {
                peakAirFallDistance = 0.0F;
            }
            LANDING.step(dt);
        } else {
            LANDING.reset();
            if (isOnGround) {
                peakAirFallDistance = 0.0F;
            }
        }
        wasOnGround = isOnGround;

        float finalPitch = MathHelper.clamp(currentPitchOffset + LANDING.getPosition(), -28.0F, 28.0F);

        if (MobilityConfig.CLIENT.enableSkillRollCameraFlip.get() && CameraEffectsState.isSkillRolling()) {
            float p = CameraEffectsState.getSkillRollProgress();
            float smoothP = p * p * (3.0F - 2.0F * p);
            finalPitch += 360.0F * smoothP;
        }

        if (MobilityConfig.CLIENT.enableCameraShake.get()) {
            float shake = Math.min(4.0F, CameraEffectsState.getJumpShake());
            if (CameraEffectsState.isFastDropping()) {
                shake = Math.max(shake, 0.55F);
            }
            if (shake > 0.0F) {
                finalPitch += (float) (Math.sin(timeSec * 65.0D) * shake);
                event.setYaw(event.getYaw() + (float) (Math.cos(timeSec * 50.0D) * shake * 0.5F));
            }
        }

        if (Math.abs(finalPitch) > 0.05F) {
            event.setPitch(event.getPitch() + finalPitch);
        }

    }

    @SubscribeEvent
    public static void onFOVUpdate(EntityViewRenderEvent.FOVModifier event) {
        Minecraft mc = Minecraft.getInstance();
        PlayerEntity player = mc.player;
        if (player == null
                || !player.isAlive()
                || CommonMovementHandler.isMobilityBlocked(player)
                || mc.options.getCameraType() != PointOfView.FIRST_PERSON
                || !MobilityConfig.CLIENT.enableDynamicFov.get()) {
            currentFovOffset = 0.0F;
            return;
        }

        float dt = fovUpdated ? 0.0F : frameDt;
        fovUpdated = true;
        double horizSpeed = Math.sqrt(
                player.getDeltaMovement().x * player.getDeltaMovement().x
                        + player.getDeltaMovement().z * player.getDeltaMovement().z
        );

        float targetFovOffset = 0.0F;
        float maxOffset = MobilityConfig.CLIENT.maxFovOffset.get().floatValue();
        float speedFactor = (float) MathHelper.clamp((horizSpeed - 0.22D) / 0.68D, 0.0D, 1.0D);
        targetFovOffset = maxOffset * 0.70F * speedFactor;
        targetFovOffset += CameraEffectsState.getFlowLevel() * 2.5F;
        targetFovOffset += CameraEffectsState.getDashImpulse() * 5.0F;
        targetFovOffset += CameraEffectsState.getDoubleJumpImpulse() * 2.0F;
        targetFovOffset = MathHelper.clamp(targetFovOffset, 0.0F, maxOffset);

        currentFovOffset = FrameDeltaTracker.expLerp(currentFovOffset, targetFovOffset, 10.0F, dt);
        event.setFOV(event.getFOV() + currentFovOffset);
    }
}
