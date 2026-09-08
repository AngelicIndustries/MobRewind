package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.*;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.Test;

public class VoidWormStateTest {

    @Test
    public void saveRoundTripRetainsMembershipInjuryAndPortalPose() {
        VoidWormChain c = VoidWormChain.create(31, 4);
        VoidWormChain.Node n = c.get(3);
        c.setHealth(n, 5);
        n.positioned = true;
        n.x = 15;
        n.y = 220;
        n.z = -12;
        n.yaw = 179;
        n.pitch = -30;
        n.bank = -45;
        n.portalTicks = 9;
        VoidWormChain restored = VoidWormChainIO.read(VoidWormChainIO.write(c));
        assertEquals(31, restored.size());
        assertEquals(4, restored.tailCount());
        VoidWormChain.Node r = restored.get(3);
        assertEquals(n.id, r.id);
        assertEquals(5, r.health(), 0);
        assertTrue(r.positioned);
        assertEquals(15, r.x, 0);
        assertEquals(220, r.y, 0);
        assertEquals(-12, r.z, 0);
        assertEquals(179, r.yaw, 0);
        assertEquals(-30, r.pitch, 0);
        assertEquals(-45, r.bank, 0);
        assertEquals(9, r.portalTicks);
    }

    @Test
    public void emptySavedChainDoesNotRegrow() {
        assertEquals(
            0,
            VoidWormChainIO.read(VoidWormChainIO.write(VoidWormChain.create(0, 3)))
                .size());
    }

    @Test
    public void malformedPoseCannotIntroduceNaNButFullRollsAreValid() {
        NBTTagCompound n = VoidWormChainIO.write(VoidWormChain.create(1, 1));
        NBTTagCompound p = n.getTagList("Nodes", 10)
            .getCompoundTagAt(0);
        p.setBoolean("Positioned", true);
        p.setDouble("X", Double.NaN);
        p.setFloat("Yaw", Float.POSITIVE_INFINITY);
        p.setFloat("Pitch", 10000);
        p.setFloat("Bank", -1815);
        p.setInteger("PortalTicks", Integer.MAX_VALUE);
        VoidWormChain.Node r = VoidWormChainIO.read(n)
            .get(0);
        assertFalse(r.positioned);
        assertEquals(0, r.x, 0);
        assertEquals(0, r.yaw, 0);
        assertEquals(90, r.pitch, 0);
        assertEquals(-1815, r.bank, 0);
        assertEquals(1024, r.portalTicks);
    }

    @Test
    public void yawWrapHasOneShortArcAndVerticalFlightRetainsHeading() {
        assertEquals(-179, VoidWormMath.turn(179, -179, 12), 0);
        assertEquals(179, VoidWormMath.turn(-179, 179, 12), 0);
        assertEquals(42, VoidWormMath.flightYaw(42, 0, 0, 12), 0);
        assertEquals(12, Math.abs(VoidWormMath.turn(0, 179, 12)), 0);
    }

    @Test
    public void rollAccumulatesLikeSourceAndUnwindsWithoutYawWrapArtifacts() {
        float bank = 0;
        for (int i = 0; i < 10000; i++) {
            bank = VoidWormMath.bank(bank, i % 2 == 0 ? 179 : -179, i % 2 == 0 ? -179 : 179);
            assertTrue(Math.abs(bank) <= 15);
        }
        for (int i = 0; i < 48; i++) bank = VoidWormMath.bank(bank, 3, 0);
        assertEquals(720, bank, 0); // The source models halve this: one complete visible roll.
        for (int i = 0; i < 36; i++) bank = VoidWormMath.bank(bank, 0, 0);
        assertEquals(0, bank, 0);
        assertEquals(-15, VoidWormMath.bank(0, 179, -179), 0);
        assertEquals(15, VoidWormMath.bank(0, -179, 179), 0);
        assertEquals(0, VoidWormMath.bank(0, 0, .04F), 0);
        assertEquals(0, VoidWormMath.finiteRoll(Float.NaN), 0);
        assertEquals(0, VoidWormMath.finiteRoll(Float.POSITIVE_INFINITY), 0);
    }

    @Test
    public void segmentsFollowDirectionAndSlewFiveDegrees() {
        assertEquals(-5, VoidWormMath.flightPitch(0, 0, 10, 0), 0);
        assertEquals(-5, VoidWormMath.flightPitch(0, 0, .5, 0), 0);
        assertEquals(-75, VoidWormMath.flightPitch(-75, 0, 10, 0), 0);
        assertEquals(-70, VoidWormMath.flightPitch(-75, 0, 0, 0), 0);
    }

    @Test
    public void headPitchUsesSourceVerticalSpeedInsteadOfPointingVerticalDuringSlowDrift() {
        assertEquals(-1.1459156F, VoidWormMath.headPitch(0, .02), .00001);
        assertEquals(1.1459156F, VoidWormMath.headPitch(0, -.02), .00001);
        assertEquals(-22.918312F, VoidWormMath.headPitch(-20, .4), .00001);
        assertEquals(-5, VoidWormMath.headPitch(0, 10), 0);
        assertEquals(-75, VoidWormMath.headPitch(-75, 10), 0);
        assertEquals(-70, VoidWormMath.headPitch(-75, 0), 0);
        assertEquals(0, VoidWormMath.headPitch(0, Double.NaN), 0);
    }

    @Test
    public void rollHistorySurvivesMultipleTurnsAndReversals() {
        float roll = 0;
        float yaw = 179;
        for (int t = 0; t < 10000; t++) {
            float next = VoidWormMath.wrap(yaw + 3);
            roll = VoidWormMath.bank(roll, yaw, next);
            yaw = next;
        }
        assertEquals(-150000, roll, 0);
        VoidWormChain c = VoidWormChain.create(10, 3);
        c.get(0).bank = roll;
        assertEquals(
            roll,
            VoidWormChainIO.read(VoidWormChainIO.write(c))
                .get(0).bank,
            0);
        assertEquals(roll + 15, VoidWormMath.bank(roll, 3, 0), 0);
    }

    @Test
    public void sourceHomingAndSpacingConstants() {
        assertEquals(1.17F, VoidWormMath.homingSpeed(1), .00001);
        assertEquals(.6F, VoidWormMath.homingSpeed(39), .00001);
        assertEquals(.84, VoidWormMath.spacing(0, 1, false), .00001);
        assertEquals(1.3, VoidWormMath.spacing(1, 1, false), .00001);
        assertEquals(1.65, VoidWormMath.spacing(1, 1, true), .00001);
    }
}
