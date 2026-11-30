package industries.angelic.mobrewind;

import static org.junit.Assert.*;

import org.junit.Test;

import industries.angelic.mobrewind.common.entity.ai.ColossoteusCombatRules;
import industries.angelic.mobrewind.common.entity.ai.ColossoteusMotor;

/** Pure steering helpers for the rewritten mover: yaw slew, thrust falloff, and the nose-down depth gate. */
public class ColossoteusSteeringTest {

    @Test
    public void noseDownPitchNeedsWaterAboveTheTrailingBody() {
        assertEquals(0, ColossoteusMotor.submergedPitch(25, 8), 0);
        assertEquals(0, ColossoteusMotor.submergedPitch(25, 12), 0);
        assertEquals(10, ColossoteusMotor.submergedPitch(25, 17), 0);
        assertEquals(25, ColossoteusMotor.submergedPitch(25, 30), 0);
        assertEquals(-18, ColossoteusMotor.submergedPitch(-18, 5), 0);
    }

    @Test
    public void forwardThrustFallsOffWithHeadingError() {
        assertEquals(0, ColossoteusMotor.turnThrust(90), 0);
        assertEquals(0, ColossoteusMotor.turnThrust(-30), 0);
        assertEquals(.5, ColossoteusMotor.turnThrust(15), 0);
        assertEquals(.5, ColossoteusMotor.turnThrust(-15), 0);
        assertEquals(1, ColossoteusMotor.turnThrust(0), 0);
    }

    @Test
    public void verticalWaypointsDoNotLookLikeArrival() {
        assertEquals(1, ColossoteusMotor.arrivalThrust(0, 8), 0);
        assertEquals(1, ColossoteusMotor.arrivalThrust(0, -8), 0);
        assertEquals(.5, ColossoteusMotor.arrivalThrust(0, 2), 0);
        assertEquals(.5, ColossoteusMotor.arrivalThrust(2, 0), 0);
        assertEquals(1, ColossoteusMotor.arrivalThrust(3, 4), 0);
        assertEquals(0, ColossoteusMotor.arrivalThrust(0, 0), 0);
    }

    @Test
    public void deliberateHalfTurnNeverCountsAsTerrainStall() {
        float yaw = 0;
        int stuck = 0;
        for (int tick = 0; tick < 120; tick++) {
            yaw = ColossoteusMotor.approachAngle(yaw, 180, ColossoteusCombatRules.YAW_SPEED);
            float thrust = ColossoteusMotor.turnThrust(180 + yaw);
            // Even resting against a shelf must not count as stuck while thrust is gated for turning.
            if (thrust == 0) {
                stuck = ColossoteusMotor.nextStuckTicks(stuck, true, thrust, 0);
                assertEquals(0, stuck);
            }
            assertEquals(0, ColossoteusMotor.nextStuckTicks(20, false, thrust, 0));
        }
        assertEquals(-180, yaw, 0);
    }

    @Test
    public void genuineBlockedTravelStillRecoversAndResetsOnProgress() {
        int stuck = 0;
        for (int tick = 0; tick < 21; tick++) stuck = ColossoteusMotor.nextStuckTicks(stuck, true, 1, 0);
        assertEquals(21, stuck);
        assertEquals(0, ColossoteusMotor.nextStuckTicks(stuck, true, 1, .1));
        assertEquals(0, ColossoteusMotor.nextStuckTicks(stuck, false, 1, 0));
        assertEquals(0, ColossoteusMotor.nextStuckTicks(stuck, true, 0, 0));
        assertEquals(0, ColossoteusMotor.nextStuckTicks(stuck, true, .01F, 0));
    }

    @Test
    public void enormousAnimalTurnsAtACappedRate() {
        float yaw = 0;
        int ticks = (int) Math.ceil(180 / ColossoteusCombatRules.YAW_SPEED);
        for (int i = 0; i < ticks; i++) {
            float next = ColossoteusMotor.approachAngle(yaw, 180, ColossoteusCombatRules.YAW_SPEED);
            assertEquals(-ColossoteusCombatRules.YAW_SPEED, next - yaw, 1E-4);
            yaw = next;
        }
        assertEquals(-180, yaw, 0);
    }

    @Test
    public void crossingYawSeamTakesTheShortPathWithoutTeleporting() {
        assertEquals(181, ColossoteusMotor.approachAngle(179, -179, 10), 0);
        assertEquals(-181, ColossoteusMotor.approachAngle(-179, 179, 10), 0);
        assertEquals(350, ColossoteusMotor.approachAngle(340, 10, 10), 0);
    }

    @Test
    public void fullTurnsDoNotChangeSteeringDirectionOrSlewRate() {
        for (int turns = -10; turns <= 10; turns++) for (int yaw = -180; yaw <= 180; yaw += 5) {
            float expected = ColossoteusMotor.approachAngle(yaw, 135, 10);
            float actual = ColossoteusMotor.approachAngle(yaw + turns * 360, 135, 10);
            assertEquals(expected + turns * 360, actual, 0);
            assertTrue(Math.abs(actual - (yaw + turns * 360)) <= 10);
        }
    }

    @Test
    public void reversingAnAwayFacingSwimmerConvergesMonotonically() {
        float yaw = -90;
        for (int tick = 0; tick < 18; tick++) {
            float next = ColossoteusMotor.approachAngle(yaw, 90, 10);
            assertEquals(-10, next - yaw, 0);
            yaw = next;
        }
        assertEquals(-270, yaw, 0);
        assertEquals(yaw, ColossoteusMotor.approachAngle(yaw, 90, 10), 0);
    }
}
