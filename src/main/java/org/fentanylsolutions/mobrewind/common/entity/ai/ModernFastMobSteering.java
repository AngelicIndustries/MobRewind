package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.util.MathHelper;

/** Steering compatibility for modern mobs whose speed exceeds the assumptions of the legacy move helper. */
public final class ModernFastMobSteering {

    public static final float MODERN_TURN_LIMIT = 90;

    public static float turnDifference(float currentYaw, float targetYaw) {
        return Math.abs(MathHelper.wrapAngleTo180_float(targetYaw - currentYaw));
    }

    public static double momentumRetention(float turnDifference) {
        if (turnDifference <= 45) return 1;
        return Math.max(0, 1 - (turnDifference - 45) / 90);
    }

    private ModernFastMobSteering() {}
}
