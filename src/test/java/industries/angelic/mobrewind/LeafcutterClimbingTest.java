package industries.angelic.mobrewind;

import static org.junit.Assert.*;

import org.junit.Test;

import industries.angelic.mobrewind.common.entity.EntityLeafcutterAnt;

public class LeafcutterClimbingTest {

    @Test
    public void finishesTheLastQuarterBlockWithoutOvershooting() {
        // Feet heights from the live one-, two-, and three-block ledge reproductions.
        double[] starts = { 180.84, 181.79760000228865, 182.77760000228855 };
        for (int i = 0; i < starts.length; i++) {
            double y = starts[i], target = 181 + i;
            for (int tick = 0; tick < 10; tick++) {
                double step = EntityLeafcutterAnt.climbingStep(target - y);
                assertTrue(step >= 0 && step <= .14);
                y += step;
                assertTrue(y <= target);
            }
            assertEquals(target, y, 0);
            assertEquals(0, EntityLeafcutterAnt.climbingStep(target - y), 0);
        }
    }

    @Test
    public void descentAlsoConvergesWithoutReversals() {
        double y = 182.03;
        for (int tick = 0; tick < 30; tick++) {
            double step = EntityLeafcutterAnt.climbingStep(180 - y);
            assertTrue(step <= 0 && step >= -.14);
            y += step;
            assertTrue(y >= 180);
        }
        assertEquals(180, y, 0);
    }

    @Test
    public void invalidInputCannotBecomeMotion() {
        assertEquals(0, EntityLeafcutterAnt.climbingStep(Double.NaN), 0);
        assertEquals(0, EntityLeafcutterAnt.climbingStep(Double.POSITIVE_INFINITY), 0);
        assertEquals(0, EntityLeafcutterAnt.climbingStep(Double.NEGATIVE_INFINITY), 0);
    }
}
