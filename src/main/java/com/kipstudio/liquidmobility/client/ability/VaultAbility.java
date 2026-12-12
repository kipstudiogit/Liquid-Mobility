// Copyright (C) 2026 Kettle Ignition Power Studio (K. I. P. Studio)
// SPDX-License-Identifier: GPL-3.0-only
package com.kipstudio.liquidmobility.client.ability;

import com.kipstudio.liquidmobility.capability.IMobilityData;
import com.kipstudio.liquidmobility.movement.MobilityTransitions;
import com.kipstudio.liquidmobility.client.input.ClientInputState;
import com.kipstudio.liquidmobility.client.physics.ClientParkourContext;
import com.kipstudio.liquidmobility.client.physics.WallProbe;
import com.kipstudio.liquidmobility.movement.MobilitySpeed;
import com.kipstudio.liquidmobility.client.render.CameraEffectsState;
import com.kipstudio.liquidmobility.config.MobilityConfig;
import com.kipstudio.liquidmobility.core.JumpActionType;
import com.kipstudio.liquidmobility.network.MobilityNetwork;
import com.kipstudio.liquidmobility.network.PacketParkourJump;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.vector.Vector3d;

import java.util.Random;

@SuppressWarnings("null")
public class VaultAbility implements IParkourAbility {
    private static final Random RANDOM = new Random();

    @Override
    public void tick(ClientPlayerEntity player, IMobilityData data, ClientInputState input, ClientParkourContext ctx) {
        if (!MobilityConfig.COMMON.enableVault.get() || ctx.isJumpConsumed() || data.getDashTicks() > 0
                || data.getSlideTicks() > 0 || data.isFastDropping() || data.getVaultCooldown() > 0) {
            return;
        }

        Vector3d motion = player.getDeltaMovement();
        double horizSpeed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);

        if (player.isOnGround()
                && input.hasSprintIntent()
                && input.getForwardAxis() > 0.0F
                && (horizSpeed > MobilityConfig.COMMON.vaultMinHorizontalSpeed.get() || player.horizontalCollision)
                && WallProbe.canStepVault(player, motion)) {
            boolean springboard = input.isJumpDown();
            double vertBoost = MobilityConfig.COMMON.vaultVerticalBoost.get();
            if (springboard) {
                vertBoost += MobilityConfig.COMMON.springboardVaultBonus.get();
            }

            double horizMult = springboard ? 1.10D : 1.04D;
            float yawRad = player.yRot * ((float) Math.PI / 180.0F);
            double fwdX = -Math.sin(yawRad) * 0.4D;
            double fwdZ = Math.cos(yawRad) * 0.4D;
            double nextX = horizSpeed > 0.05D ? motion.x * horizMult : fwdX;
            double nextZ = horizSpeed > 0.05D ? motion.z * horizMult : fwdZ;
            double scale = MobilitySpeed.limitScale(nextX, nextZ, MobilityConfig.COMMON.maxParkourHorizontalSpeed.get());

            player.setDeltaMovement(nextX * scale, vertBoost, nextZ * scale);
            ctx.consumeJump();
            MobilityTransitions.finishVault(data);
            player.setSprinting(true);
            player.fallDistance = 0.0F;
            ctx.resetAirFallDistance();
            CameraEffectsState.consumePendingFallDistance();
            ctx.addFlow(springboard ? 0.22F : 0.16F);
            CameraEffectsState.triggerVault();
            player.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.55F, randomPitch());
            MobilityNetwork.CHANNEL.sendToServer(new PacketParkourJump(JumpActionType.VAULT));
            return;
        }

        if (player.horizontalCollision && !player.isOnGround() && input.getForwardAxis() > 0.0F) {
            Vector3d ledgeDir = WallProbe.detectLedgeDirection(player);
            if (ledgeDir != null) {
                boolean springboard = input.isJumpDown();
                double ledgeBoost = MobilityConfig.COMMON.ledgeVaultVerticalBoost.get();
                if (springboard) {
                    ledgeBoost += MobilityConfig.COMMON.springboardVaultBonus.get() * 0.8D;
                }

                MobilityTransitions.finishVault(data);
                CameraEffectsState.setActiveWallDirection(com.kipstudio.liquidmobility.core.WallDirection.NONE);
                double speed = Math.min(0.40D, MobilityConfig.COMMON.maxParkourHorizontalSpeed.get());
                player.setDeltaMovement(ledgeDir.x * speed, ledgeBoost, ledgeDir.z * speed);
                ctx.consumeJump();
                player.fallDistance = 0.0F;
                ctx.resetAirFallDistance();
                CameraEffectsState.consumePendingFallDistance();
                ctx.addFlow(0.18F);
                CameraEffectsState.triggerVault();
                player.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, randomPitch());
                MobilityNetwork.CHANNEL.sendToServer(new PacketParkourJump(JumpActionType.VAULT));
            }
        }
    }

    private float randomPitch() {
        return 1.3F + RANDOM.nextFloat() * 0.4F;
    }
}
