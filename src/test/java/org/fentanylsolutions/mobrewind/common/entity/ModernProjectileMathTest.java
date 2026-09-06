package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import net.minecraft.util.Vec3;

import org.junit.Test;

public class ModernProjectileMathTest {

    @Test
    public void noSpreadNormalizesDirection() {
        Vec3 v = ModernProjectileMath.shoot(new Random(1), 3, 4, 0, 1.6F, 0);
        assertEquals(1.6F * .6, v.xCoord, 1E-12);
        assertEquals(1.6F * .8, v.yCoord, 1E-12);
        assertEquals(0, v.zCoord, 0);
    }

    @Test
    public void exactModernTriangularSampling() {
        Random expected = new Random(51), actual = new Random(51);
        Vec3 v = ModernProjectileMath.shoot(actual, 0, 0, 1, 1.6F, 6);
        assertEquals((expected.nextDouble() - expected.nextDouble()) * .0172275 * 6 * 1.6F, v.xCoord, 1E-12);
        assertEquals((expected.nextDouble() - expected.nextDouble()) * .0172275 * 6 * 1.6F, v.yCoord, 1E-12);
        assertEquals((1 + (expected.nextDouble() - expected.nextDouble()) * .0172275 * 6) * 1.6F, v.zCoord, 1E-12);
    }

    @Test
    public void damageMatchesModernBoundsAndCenter() {
        Random random = new Random(791);
        double total = 0;
        for (int i = 0; i < 10000; i++) {
            double damage = ModernProjectileMath.arrowDamage(random, 1, 2);
            assertTrue(damage >= 2.22 - .57425 && damage <= 2.22 + .57425);
            total += damage;
        }
        assertEquals(2.22, total / 10000, .01);
    }

    @Test
    public void zeroVectorRemainsFinite() {
        Vec3 v = ModernProjectileMath.shoot(new Random(1), 0, 0, 0, 1.6F, 0);
        assertEquals(0, v.lengthVector(), 0);
    }
}
