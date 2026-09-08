package org.fentanylsolutions.mobrewind.common.entity;

/** Geometry shared by the live controller, multipart projections and deterministic tests. */
final class VoidWormMath {

    static float clamp(float v, float min, float max) {
        return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : 0;
    }

    static float wrap(float degrees) {
        if (!Float.isFinite(degrees)) return 0;
        float f = degrees % 360;
        if (f >= 180) f -= 360;
        if (f < -180) f += 360;
        return f;
    }

    static float turn(float current, float target, float step) {
        return wrap(current + clamp(wrap(target - current), -step, step));
    }

    static float flightYaw(float current, double x, double z, float maxStep) {
        if (!Double.isFinite(x + z) || x * x + z * z < .0001) return wrap(current);
        return turn(current, (float) Math.toDegrees(-Math.atan2(x, z)), maxStep);
    }

    static float flightPitch(float current, double x, double y, double z) {
        double horizontal = Math.sqrt(x * x + z * z);
        float desired = x * x + y * y + z * z < .0001 ? 0
            : clamp((float) Math.toDegrees(-Math.atan2(y, horizontal)), -75, 75);
        return turn(current, desired, 5);
    }

    static float bank(float current, float previousYaw, float yaw) {
        current = finiteRoll(current);
        float turn = wrap(previousYaw - yaw);
        // This is an accumulated roll, not a bounded banking angle. The source models render half of it.
        if (turn > .05F) return current + 15;
        if (turn < -.05F) return current - 15;
        return current + clamp(-current, -20, 20);
    }

    static float finiteRoll(float roll) {
        return Float.isFinite(roll) ? roll : 0;
    }

    static float headPitch(float current, double verticalVelocity) {
        // Source head pitch is proportional to vertical speed; the body separately follows segment geometry.
        // atan2 here makes an almost stationary upward drift tip the head vertically above a level body.
        float desired = clamp((float) Math.toDegrees(-verticalVelocity), -75, 75);
        return turn(current, desired, 5);
    }

    static double spacing(int index, float scale, boolean tail) {
        double radius = 1 + scale * (tail ? .65 : .3) + (index == 0 ? .8 : 0);
        return index == 0 ? radius * (tail ? .8 : .4) : radius;
    }

    static double followY(double parentY, double previousParentY, float scale) {
        double maxLag = 1.2 * (scale + .5);
        // Preserve the one-tick trail, but continuously limit stretching. Snapping to parentY when
        // crossing maxLag changes position by a whole segment height and sends a pulse down the chain.
        return parentY - Math.max(-maxLag, Math.min(maxLag, parentY - previousParentY));
    }

    static float homingSpeed(int progress) {
        return Math.max(1 - Math.max(0, Math.min(40, progress)) / 40F, .5F) * 1.2F;
    }

    private VoidWormMath() {}
}
