package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import org.fentanylsolutions.mobrewind.common.entity.ColossoteusPresentation;
import org.fentanylsolutions.mobrewind.common.entity.ai.ColossoteusCombatRules;
import org.junit.Test;

public class ColossoteusPresentationTest {

    @Test
    public void preciseContinuousTurnDoesNotPauseBetweenByteLookPackets() {
        float client = -90;
        for (int tick = 1; tick <= 240; tick++) {
            float server = -90 - tick * 1.5F;
            float next = ColossoteusPresentation.followAngle(client, server);
            assertTrue(next < client);
            assertTrue(client - next <= 1.5001F);
            assertTrue(next >= server);
            client = next;
        }
        assertEquals(-450 + 1.5, client, .0001);
        for (int tick = 0; tick < 30; tick++) {
            float next = ColossoteusPresentation.followAngle(client, -450);
            assertTrue(next <= client && next >= -450);
            client = next;
        }
        assertEquals(-450, client, .0001);
    }

    @Test
    public void preciseAnglesCrossTheWrapSeamWithoutAFullTurn() {
        assertEquals(180, ColossoteusPresentation.followAngle(179, -179), 0);
        assertEquals(-180, ColossoteusPresentation.followAngle(-179, 179), 0);
    }

    @Test
    public void limbClockUsesSubticksWithoutPeriodicWorldTimeResets() {
        double previous = ColossoteusPresentation.animationTime(4710, 0, 0, 0);
        for (int frame = 1; frame <= 6000; frame++) {
            double time = ColossoteusPresentation.animationTime(4710, 0, frame / 3, (frame % 3) / 3F);
            assertEquals(1D / 3, time - previous, .00001);
            previous = time;
        }
        // A late tracker gets the server phase, not a fresh loop at zero.
        assertEquals(9000.5, ColossoteusPresentation.animationTime(9000, 80, 80, .5F), 0);
    }

    @Test
    public void distantSwimmerEndsRetreatWithoutWaitingForTheTimerOrSixteenBlockRadius() {
        for (double distance : new double[] { 5, 16, 77.281, 128.396, 200, 256 })
            assertTrue(ColossoteusCombatRules.swimmerEndsRetreat(true, true, distance * distance));
        assertFalse(ColossoteusCombatRules.swimmerEndsRetreat(true, false, 5 * 5));
        assertFalse(ColossoteusCombatRules.swimmerEndsRetreat(false, true, 5 * 5));
        assertFalse(ColossoteusCombatRules.swimmerEndsRetreat(true, true, 257 * 257));
    }
}
