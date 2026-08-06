package org.fentanylsolutions.mobrewind.common.entity;

/**
 * Allocation-free arc-length history used by Bone Serpent segments. Sampling the path actually travelled by the
 * head avoids the oscillation and corner cutting caused by recursively copying segment transforms.
 */
final class BoneSerpentTrail {

    static final int CAPACITY = 144;
    static final double MAX_POINT_SPACING = 0.1D;
    static final double TELEPORT_DISTANCE = 8;

    private final double[] x = new double[CAPACITY];
    private final double[] y = new double[CAPACITY];
    private final double[] z = new double[CAPACITY];
    private int oldest;
    private int size;
    private double lastInputX;
    private double lastInputY;
    private double lastInputZ;
    private boolean hasLastInput;

    double update(double currentX, double currentY, double currentZ) {
        double inputDistance = 0;
        if (hasLastInput) {
            double inputDeltaX = currentX - lastInputX;
            double inputDeltaY = currentY - lastInputY;
            double inputDeltaZ = currentZ - lastInputZ;
            inputDistance = Math
                .sqrt(inputDeltaX * inputDeltaX + inputDeltaY * inputDeltaY + inputDeltaZ * inputDeltaZ);
        }
        lastInputX = currentX;
        lastInputY = currentY;
        lastInputZ = currentZ;
        hasLastInput = true;

        if (size == 0) {
            append(currentX, currentY, currentZ);
            return inputDistance;
        }

        int newest = indexFromOldest(size - 1);
        double deltaX = currentX - x[newest];
        double deltaY = currentY - y[newest];
        double deltaZ = currentZ - z[newest];
        double distanceSquared = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
        if (distanceSquared > TELEPORT_DISTANCE * TELEPORT_DISTANCE) {
            clear();
            append(currentX, currentY, currentZ);
            return inputDistance;
        }

        double distance = Math.sqrt(distanceSquared);
        if (distance < MAX_POINT_SPACING) return inputDistance;

        double inverseDistance = 1 / distance;
        double directionX = deltaX * inverseDistance;
        double directionY = deltaY * inverseDistance;
        double directionZ = deltaZ * inverseDistance;
        int steps = (int) Math.floor(distance / MAX_POINT_SPACING);
        double originX = x[newest];
        double originY = y[newest];
        double originZ = z[newest];
        for (int step = 1; step <= steps; ++step) {
            double travelled = Math.min(distance, step * MAX_POINT_SPACING);
            append(
                originX + directionX * travelled,
                originY + directionY * travelled,
                originZ + directionZ * travelled);
        }
        return inputDistance;
    }

    void sample(double currentX, double currentY, double currentZ, double distance, double fallbackX, double fallbackY,
        double fallbackZ, double[] result) {
        double fromX = currentX;
        double fromY = currentY;
        double fromZ = currentZ;
        double remaining = Math.max(0, distance);

        for (int offset = size - 1; offset >= 0; --offset) {
            int index = indexFromOldest(offset);
            double edgeX = x[index] - fromX;
            double edgeY = y[index] - fromY;
            double edgeZ = z[index] - fromZ;
            double edgeLength = Math.sqrt(edgeX * edgeX + edgeY * edgeY + edgeZ * edgeZ);
            if (edgeLength <= 1.0E-8D) continue;

            if (remaining <= edgeLength) {
                double progress = remaining / edgeLength;
                result[0] = fromX + edgeX * progress;
                result[1] = fromY + edgeY * progress;
                result[2] = fromZ + edgeZ * progress;
                return;
            }
            remaining -= edgeLength;
            fromX = x[index];
            fromY = y[index];
            fromZ = z[index];
        }

        // Only positions actually travelled by the head may bend the body vertically. Extending a cold/short trail
        // along a saved breach pitch creates an enormous upright body when a serpent is loaded or starts tracking.
        // Keep the unrecorded part horizontal until real movement history replaces it.
        double fallbackLength = Math.sqrt(fallbackX * fallbackX + fallbackZ * fallbackZ);
        fallbackY = 0;
        if (fallbackLength <= 1.0E-8D) {
            fallbackX = 0;
            fallbackZ = -1;
        } else {
            fallbackX /= fallbackLength;
            fallbackZ /= fallbackLength;
        }
        result[0] = fromX + fallbackX * remaining;
        result[1] = fromY + fallbackY * remaining;
        result[2] = fromZ + fallbackZ * remaining;
    }

    /** Replaces both recorded geometry and the input cursor, for example before seeding a newly tracking client. */
    void reset() {
        clear();
        hasLastInput = false;
    }

    private void append(double pointX, double pointY, double pointZ) {
        int index;
        if (size < CAPACITY) {
            index = indexFromOldest(size++);
        } else {
            oldest = (oldest + 1) % CAPACITY;
            index = indexFromOldest(size - 1);
        }
        x[index] = pointX;
        y[index] = pointY;
        z[index] = pointZ;
    }

    private int indexFromOldest(int offset) {
        return (oldest + offset) % CAPACITY;
    }

    private void clear() {
        oldest = 0;
        size = 0;
    }
}
