package org.fentanylsolutions.mobrewind.common.entity;

import java.util.Random;

import net.minecraft.util.Vec3;

/** Minecraft 1.20.1 Projectile.shoot / AbstractArrow enchantment sampling. No shared mob RNG consumption. */
public final class ModernProjectileMath {

    public static double triangle(Random random, double center, double spread) {
        return center + spread * (random.nextDouble() - random.nextDouble());
    }

    public static Vec3 shoot(Random random, double dx, double dy, double dz, float speed, float inaccuracy) {
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1E-4) {
            dx = dy = dz = 0;
        } else {
            dx /= length;
            dy /= length;
            dz /= length;
        }
        double spread = .0172275 * inaccuracy;
        return Vec3.createVectorHelper(
            (dx + triangle(random, 0, spread)) * speed,
            (dy + triangle(random, 0, spread)) * speed,
            (dz + triangle(random, 0, spread)) * speed);
    }

    public static double arrowDamage(Random random, float power, int difficulty) {
        return power * 2F + triangle(random, difficulty * .11, .57425);
    }

    private ModernProjectileMath() {}
}
