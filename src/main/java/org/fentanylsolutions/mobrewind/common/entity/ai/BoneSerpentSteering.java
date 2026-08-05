package org.fentanylsolutions.mobrewind.common.entity.ai;

final class BoneSerpentSteering {

    private BoneSerpentSteering() {}

    static void seek(double velocityX, double velocityY, double velocityZ, double offsetX, double offsetY,
        double offsetZ, double maximumSpeed, double maximumAcceleration, double[] result) {
        double offsetLength = length(offsetX, offsetY, offsetZ);
        if (offsetLength <= 1.0E-8D) {
            result[0] = velocityX;
            result[1] = velocityY;
            result[2] = velocityZ;
            return;
        }

        double desiredX = offsetX / offsetLength * maximumSpeed;
        double desiredY = offsetY / offsetLength * maximumSpeed;
        double desiredZ = offsetZ / offsetLength * maximumSpeed;
        double accelerationX = desiredX - velocityX;
        double accelerationY = desiredY - velocityY;
        double accelerationZ = desiredZ - velocityZ;
        double accelerationLength = length(accelerationX, accelerationY, accelerationZ);
        if (accelerationLength > maximumAcceleration) {
            double scale = maximumAcceleration / accelerationLength;
            accelerationX *= scale;
            accelerationY *= scale;
            accelerationZ *= scale;
        }

        result[0] = velocityX + accelerationX;
        result[1] = velocityY + accelerationY;
        result[2] = velocityZ + accelerationZ;
    }

    private static double length(double x, double y, double z) {
        return Math.sqrt(x * x + y * y + z * z);
    }
}
