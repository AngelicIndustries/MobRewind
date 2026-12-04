/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.util.MathHelper;

import industries.angelic.behavioral.core.motion.Move;
import industries.angelic.behavioral.entity.Motor;
import industries.angelic.mobrewind.common.entity.EntityCachalotWhale;

/**
 * The cachalot's motor, the one writer of its orientation. It turns toward where it goes, 6 degrees a tick or 2 while
 * charging, tilts toward it within 45 degrees, and swims along its pitch once within 60 degrees of its course.
 * Charging, it drives straight at its prey. Beached, asleep, spouting or out of the water it does nothing; with
 * nothing asked, it levels out.
 */
public final class CachalotMotor implements Motor {

    private final EntityCachalotWhale whale;

    public CachalotMotor(EntityCachalotWhale whale) {
        this.whale = whale;
    }

    @Override
    public void commit(Move move) {
        rest();
        if (whale.isNoAI() || whale.isBeached()
            || whale.isSleeping()
            || whale.getSpoutTimer() > 0
            || !whale.isInWater()) return;
        if (move == null || move.isLaunch()) {
            whale.rotationPitch = turn(whale.rotationPitch, 0, 3);
            return;
        }
        boolean moving = move.isTowardPoint() && move.speed() > 0;
        double dx, dy, dz;
        float wantedYaw, wantedPitch;
        if (move.isTowardPoint()) {
            dx = move.x() - whale.posX;
            dy = move.y() - whale.posY;
            dz = move.z() - whale.posZ;
            wantedYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            wantedPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        } else {
            wantedYaw = move.yawFrom(whale.posX, whale.posZ);
            wantedPitch = move.pitchFrom(whale.posX, whale.posY, whale.posZ);
            dx = -Math.sin(Math.toRadians(wantedYaw));
            dz = Math.cos(Math.toRadians(wantedYaw));
            dy = 0;
        }
        double horizontal = Math.sqrt(dx * dx + dz * dz), length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (moving && length < .35) return;
        if (horizontal > .15) whale.rotationYaw = turn(whale.rotationYaw, wantedYaw, whale.isCharging() ? 2 : 6);
        whale.rotationPitch = turn(
            whale.rotationPitch,
            whale.isGrabbing() ? 0 : MathHelper.clamp_float(wantedPitch, -45, 45),
            whale.isCharging() ? 2 : 5);
        whale.rotationYawHead = whale.renderYawOffset = whale.rotationYaw;
        if (!moving) return;
        double alignment = Math.cos(Math.toRadians(MathHelper.wrapAngleTo180_float(wantedYaw - whale.rotationYaw)));
        if (horizontal > .2 && alignment < .5) return;
        float thrust = (float) (move.speed() * 3
            * whale.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getAttributeValue());
        float pitch = (float) Math.toRadians(whale.rotationPitch);
        whale.setAIMoveSpeed(thrust * .02F);
        whale.setMoveForward(MathHelper.cos(pitch));
        if (whale.isCharging()) {
            whale.motionX = dx / length * .5 + whale.motionX * .8;
            whale.motionY = dy / length * .5 + whale.motionY * .8;
            whale.motionZ = dz / length * .5 + whale.motionZ * .8;
            double magnitude = Math
                .sqrt(whale.motionX * whale.motionX + whale.motionY * whale.motionY + whale.motionZ * whale.motionZ);
            if (magnitude > 1.8) {
                whale.motionX *= 1.8 / magnitude;
                whale.motionY *= 1.8 / magnitude;
                whale.motionZ *= 1.8 / magnitude;
            }
        } else whale.motionY = MathHelper.clamp_double(whale.motionY + dy / length * thrust * .02, -.35, .35);
    }

    @Override
    public void rest() {
        whale.setAIMoveSpeed(0);
        whale.setMoveForward(0);
    }

    private static float turn(float current, float target, float step) {
        return current + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(target - current), -step, step);
    }
}
