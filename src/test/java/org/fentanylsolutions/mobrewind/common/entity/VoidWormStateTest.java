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
    public void malformedPoseCannotIntroduceNaNOrUnboundedAnimation() {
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
        assertEquals(-60, r.bank, 0);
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
    public void bankingCannotAccumulateWithNoiseOrYawWraps() {
        float bank = 0;
        for (int i = 0; i < 10000; i++) {
            bank = VoidWormMath.bank(bank, i % 2 == 0 ? 179 : -179, i % 2 == 0 ? -179 : 179);
            assertTrue(Math.abs(bank) <= 6);
        }
        for (int i = 0; i < 10000; i++) bank = VoidWormMath.bank(bank, 90, 0);
        assertEquals(60, bank, 0);
        for (int i = 0; i < 4; i++) bank = VoidWormMath.bank(bank, 0, 0);
        assertEquals(0, bank, 0);
    }

    @Test
    public void pitchUsesDirectionNotVelocityMagnitudeAndSlewsFiveDegrees() {
        assertEquals(-5, VoidWormMath.flightPitch(0, 0, 10, 0), 0);
        assertEquals(-5, VoidWormMath.flightPitch(0, 0, .5, 0), 0);
        assertEquals(-75, VoidWormMath.flightPitch(-75, 0, 10, 0), 0);
        assertEquals(-70, VoidWormMath.flightPitch(-75, 0, 0, 0), 0);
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
