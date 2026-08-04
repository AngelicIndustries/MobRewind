package org.fentanylsolutions.mobrewind.common.entity.ai;

/** Continuous waypoint checks for fast mobs that can cross a node between legacy path ticks. */
public final class ModernPathNodeHelper {

    private static final double LEGACY_FAST_FINAL_NODE_DISTANCE = 0.8D;

    public static boolean hasReachedNode(float entityWidth, double previousX, double previousZ, double x, double y,
        double z, double nodeX, double nodeY, double nodeZ) {
        return hasReachedNode(modernWaypointDistance(entityWidth), previousX, previousZ, x, y, z, nodeX, nodeY, nodeZ);
    }

    public static boolean hasReachedFastFinalNode(float entityWidth, double previousX, double previousZ, double x,
        double y, double z, double nodeX, double nodeY, double nodeZ) {
        return hasReachedNode(
            Math.max(modernWaypointDistance(entityWidth), LEGACY_FAST_FINAL_NODE_DISTANCE),
            previousX,
            previousZ,
            x,
            y,
            z,
            nodeX,
            nodeY,
            nodeZ);
    }

    private static boolean hasReachedNode(double threshold, double previousX, double previousZ, double x, double y,
        double z, double nodeX, double nodeY, double nodeZ) {
        if (Math.abs(y - nodeY) >= 1) return false;
        double deltaX = x - nodeX;
        double deltaZ = z - nodeZ;
        if (Math.abs(deltaX) < threshold && Math.abs(deltaZ) < threshold) return true;

        double movementX = x - previousX;
        double movementZ = z - previousZ;
        double movementLengthSquared = movementX * movementX + movementZ * movementZ;
        if (movementLengthSquared <= 1.0E-8D) return false;

        double progress = ((nodeX - previousX) * movementX + (nodeZ - previousZ) * movementZ) / movementLengthSquared;
        if (progress < 0 || progress > 1) return false;
        double closestX = previousX + movementX * progress;
        double closestZ = previousZ + movementZ * progress;
        double closestDeltaX = closestX - nodeX;
        double closestDeltaZ = closestZ - nodeZ;
        return closestDeltaX * closestDeltaX + closestDeltaZ * closestDeltaZ < threshold * threshold;
    }

    private static double modernWaypointDistance(float entityWidth) {
        return entityWidth > 0.75F ? entityWidth * 0.5D : 0.75D - entityWidth * 0.5D;
    }

    private ModernPathNodeHelper() {}
}
