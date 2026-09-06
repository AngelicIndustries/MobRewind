package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import net.minecraft.util.Vec3;

import org.junit.Test;

public class EntityEndergradeContractTest {

    @Test
    public void airborneImpulseMatchesInstrumentedModernTravel() {
        // OG 1.22.9 actual LivingEntity.travel; sprint-modified ridden speed .156, look -90.
        Vec3 impulse = EntityEndergrade.riddenMovementImpulse(0, 1, -90, 0, .156F, false);
        assertEquals(.005050397479419866, impulse.yCoord * .98, 1E-8);
        assertEquals(.013399014074469433, impulse.zCoord * .91, 1E-8);
        Vec3 diagonalLook = EntityEndergrade.riddenMovementImpulse(0, 1, -45, 0, .156F, false);
        assertEquals(.0036727796848677646, diagonalLook.yCoord * .98, 1E-8);
    }

    @Test
    public void sustainedClimbMatchesModernVelocityAndDoesNotFlip() {
        Vec3 impulse = EntityEndergrade.riddenMovementImpulse(0, 1, -90, 0, .156F, false);
        double velocity = 0;
        float pitch = 0;
        for (int tick = 1; tick <= 200; tick++) {
            velocity = (velocity + impulse.yCoord) * .98;
            pitch = EntityEndergrade.approachFlightPitch(pitch, velocity);
            assertTrue(pitch >= -45 && pitch <= 0);
        }
        assertEquals(.24807878720904403, velocity, 1E-6);
        assertEquals(-42.641602481406764, pitch, .001);
    }

    @Test
    public void allInputAxesAreNormalizedTogether() {
        Vec3 impulse = EntityEndergrade.riddenMovementImpulse(1, 1, -90, 0, .156F, false);
        assertEquals(.0156, impulse.lengthVector(), 1E-8);
        assertEquals(impulse.xCoord, impulse.zCoord, 0);
        assertEquals(.35F, impulse.yCoord / impulse.zCoord, 1E-8);
    }

    @Test
    public void backwardRetainsSourceLookHeightAndIdleDoesNotAccelerate() {
        Vec3 backward = EntityEndergrade.riddenMovementImpulse(0, -1, -45, 0, .156F, false);
        assertTrue(backward.zCoord < 0 && backward.yCoord > 0);
        assertEquals(
            0,
            EntityEndergrade.riddenMovementImpulse(1, 0, -90, 0, .156F, false)
                .lengthVector(),
            0);
        Vec3 west = EntityEndergrade.riddenMovementImpulse(0, 1, 0, 90, .156F, false);
        assertEquals(-.0156, west.xCoord, 1E-8);
        assertEquals(0, west.zCoord, 1E-8);
    }

    @Test
    public void ordinaryFlightKeepsSourcePitchSlope() {
        assertEquals(-Math.toDegrees(.01 * 3), EntityEndergrade.approachFlightPitch(0, .01), 1E-5);
        assertEquals(Math.toDegrees(.01 * 3), EntityEndergrade.approachFlightPitch(0, -.01), 1E-5);
    }

    @Test
    public void groundedMovementMatchesMeasuredModernStoneTravel() {
        Vec3 impulse = EntityEndergrade.riddenMovementImpulse(0, 1, 45, 0, .039F, true, .6F);
        double drag = EntityEndergrade.riddenHorizontalDrag(true, .6F);
        assertEquals(.03785783422875966, impulse.zCoord, 1E-8);
        assertEquals(.020670379889828165, impulse.zCoord * drag, 1E-8);
        double motion = 0;
        for (int tick = 0; tick < 200; tick++) motion = (motion + impulse.zCoord) * drag;
        assertEquals(.045529477482990466, motion, 1E-8);
        assertEquals(.0833873117117605, motion + impulse.zCoord, 1E-8);
    }

    @Test
    public void groundCruisingAndBrakingAreSlowerThanAir() {
        double groundImpulse = EntityEndergrade.riddenMovementImpulse(0, 1, 0, 0, .039F, true).zCoord;
        double airImpulse = EntityEndergrade.riddenMovementImpulse(0, 1, 0, 0, .156F, false).zCoord;
        double groundDrag = EntityEndergrade.riddenHorizontalDrag(true, .6F);
        double airDrag = EntityEndergrade.riddenHorizontalDrag(false, .6F);
        double groundMotion = 0, airMotion = 0;
        for (int tick = 0; tick < 200; tick++) {
            groundMotion = (groundMotion + groundImpulse) * groundDrag;
            airMotion = (airMotion + airImpulse) * airDrag;
        }
        assertTrue(groundMotion + groundImpulse < (airMotion + airImpulse) * .5);
        for (int tick = 0; tick < 10; tick++) {
            groundMotion *= groundDrag;
            airMotion *= airDrag;
        }
        assertTrue(groundMotion < .001);
        assertTrue(airMotion > .05);
    }

    @Test
    public void iceChangesBothGroundAccelerationAndRetention() {
        Vec3 impulse = EntityEndergrade.riddenMovementImpulse(0, 1, 0, 0, .039F, true, .98F);
        assertEquals(.008950352668762207, impulse.zCoord, 1E-9);
        assertEquals(.00798192492142391, impulse.zCoord * EntityEndergrade.riddenHorizontalDrag(true, .98F), 1E-9);
        assertEquals(
            EntityEndergrade.riddenHorizontalDrag(false, .6F),
            EntityEndergrade.riddenHorizontalDrag(false, .98F),
            0);
    }

    @Test
    public void extremeVelocityAndReversalsAreBoundedWithoutAngleWrapping() {
        float pitch = 0;
        for (double velocity : new double[] { 2.7, -2.7, 500, -500, 0 }) {
            for (int tick = 0; tick < 40; tick++) {
                float next = EntityEndergrade.approachFlightPitch(pitch, velocity);
                assertTrue(Math.abs(next) <= EntityEndergrade.MAX_FLIGHT_PITCH);
                assertTrue(Math.abs(next - pitch) <= EntityEndergrade.MAX_FLIGHT_PITCH_STEP);
                for (int frame = 0; frame <= 10; frame++) {
                    float interpolated = pitch + (next - pitch) * (frame / 10F);
                    assertTrue(Math.abs(interpolated) <= EntityEndergrade.MAX_FLIGHT_PITCH);
                }
                pitch = next;
            }
        }
        assertEquals(0, pitch, 0);
    }
}
