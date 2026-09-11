package org.fentanylsolutions.mobrewind.common.entity;

/** Continuous presentation values, independent of vanilla's quantized look packets and world-time corrections. */
public final class ColossoteusPresentation {

    private ColossoteusPresentation() {}

    public static float followAngle(float previous, float target) {
        float delta = (target - previous) % 360;
        if (delta >= 180) delta -= 360;
        if (delta < -180) delta += 360;
        // Two-tick positional interpolation has a similar steady-state delay. Never extrapolate past the server.
        return previous + delta * .5F;
    }

    public static double animationTime(int serverAnchor, int clientAnchor, int clientTick, float partial) {
        return (double) serverAnchor + (clientTick - clientAnchor) + partial;
    }
}
