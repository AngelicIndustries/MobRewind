package industries.angelic.mobrewind.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EntityOrcaContractTest {

    @Test
    public void coordinateQuadrantsSelectAllFourSourceVariants() {
        assertEquals(0, EntityOrca.determineVariant(1, -1));
        assertEquals(1, EntityOrca.determineVariant(-1, -1));
        assertEquals(2, EntityOrca.determineVariant(1, 1));
        assertEquals(3, EntityOrca.determineVariant(-1, 1));
        assertEquals(2, EntityOrca.determineVariant(0, 0));
    }

    @Test
    public void sourceSpawnHeightIsStrictlyBetweenFortyFiveAndSeaLevel() {
        assertFalse(EntityOrca.isValidSpawnHeight(45, 64));
        assertTrue(EntityOrca.isValidSpawnHeight(46, 64));
        assertTrue(EntityOrca.isValidSpawnHeight(63, 64));
        assertFalse(EntityOrca.isValidSpawnHeight(64, 64));
    }

    @Test
    public void configuredDoubleDamageTargetsReceiveExactlyTwiceBaseDamage() {
        assertEquals(10, EntityOrca.calculateAttackDamage(10, false), 0);
        assertEquals(20, EntityOrca.calculateAttackDamage(10, true), 0);
        assertEquals(7, EntityOrca.calculateAttackDamage(7.75F, false), 0);
        assertEquals(14, EntityOrca.calculateAttackDamage(7.75F, true), 0);
    }

    @Test
    public void meleeJumpUsesAuditedClampedHorizontalImpulse() {
        assertEquals(0.0225D, EntityOrca.meleeJumpHorizontalImpulse(0.5D), 1.0E-9D);
        assertEquals(0.18D, EntityOrca.meleeJumpHorizontalImpulse(2), 1.0E-9D);
        assertEquals(-0.18D, EntityOrca.meleeJumpHorizontalImpulse(-2), 1.0E-9D);
    }

    @Test
    public void shoreHopDirectionMatchesFacing() {
        assertEquals(0, EntityOrca.yawForHorizontalMotion(0, 1, 42), 1.0E-5F);
        assertEquals(-90, EntityOrca.yawForHorizontalMotion(1, 0, 42), 1.0E-5F);
        assertEquals(90, EntityOrca.yawForHorizontalMotion(-1, 0, 42), 1.0E-5F);
        assertEquals(42, EntityOrca.yawForHorizontalMotion(0, 0, 42), 1.0E-5F);
        assertEquals(0, EntityOrca.shoreHopMotionX(0, 0.2D), 1.0E-9D);
        assertEquals(0.2D, EntityOrca.shoreHopMotionZ(0, 0.2D), 1.0E-9D);
        assertEquals(-0.2D, EntityOrca.shoreHopMotionX(90, 0.2D), 1.0E-9D);
        assertEquals(0, EntityOrca.shoreHopMotionZ(90, 0.2D), 1.0E-9D);
        assertEquals(0.2D, EntityOrca.shoreHopMotionX(-90, 0.2D), 1.0E-9D);
        assertEquals(0, EntityOrca.shoreHopMotionZ(-90, 0.2D), 1.0E-9D);
    }

    @Test
    public void shoreTurnIsBoundedWhenWaterIsDirectlyBehind() {
        float firstTurn = EntityOrca.turnTowardYaw(-90, 90, 20);
        assertEquals(20, Math.abs(net.minecraft.util.MathHelper.wrapAngleTo180_float(firstTurn + 90)), 1.0E-5F);
        assertEquals(10, EntityOrca.turnTowardYaw(0, 30, 10), 1.0E-5F);
        assertEquals(-10, EntityOrca.turnTowardYaw(0, -30, 10), 1.0E-5F);
    }

    @Test
    public void equivalentNetworkHeadYawUsesTravelYawsAngleBranch() {
        assertEquals(-319, EntityOrca.normalizeYawAround(-302, 41), 1.0E-5F);
        assertEquals(181, EntityOrca.normalizeYawAround(179, -179), 1.0E-5F);
        assertEquals(-181, EntityOrca.normalizeYawAround(-179, 179), 1.0E-5F);
    }

    @Test
    public void beachedClientIgnoresHeadPacketThatArrivesAheadOfInterpolatedTravelYaw() {
        // Captured from the visible twitch: the S19 packet had already reached the server's -220.78125-degree
        // heading while the S14 travel yaw was still interpolating through -190.05208 degrees.
        assertEquals(-190.05208F, EntityOrca.resolveClientHeadYaw(-190.05208F, 139.21875F, true), 1.0E-5F);
        assertEquals(-220.78125F, EntityOrca.resolveClientHeadYaw(-190.05208F, 139.21875F, false), 1.0E-4F);
    }

    @Test
    public void delayedCombatUsesSourceContactTicks() {
        assertFalse(EntityOrca.isAnimatedHitTick(EntityOrca.ANIMATION_BITE, 3));
        assertTrue(EntityOrca.isAnimatedHitTick(EntityOrca.ANIMATION_BITE, 4));
        assertFalse(EntityOrca.isAnimatedHitTick(EntityOrca.ANIMATION_BITE, 5));
        assertFalse(EntityOrca.isAnimatedHitTick(EntityOrca.ANIMATION_TAILSWING, 5));
        assertTrue(EntityOrca.isAnimatedHitTick(EntityOrca.ANIMATION_TAILSWING, 6));
        assertFalse(EntityOrca.isAnimatedHitTick(EntityOrca.ANIMATION_TAILSWING, 7));
    }

    @Test
    public void meleeReachUsesModernMeleeAttackGoalFormula() {
        assertEquals(56.85D, EntityOrca.meleeAttackReachSquared(3.75F, 0.6F), 1.0E-5D);
    }

    @Test
    public void airAndMoistureCapacitiesMatchSource() {
        assertEquals(4800, EntityOrca.MAX_AIR);
        assertEquals(2400, EntityOrca.MAX_MOISTNESS);
    }
}
