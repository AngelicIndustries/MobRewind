package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import org.fentanylsolutions.mobrewind.common.entity.ai.ColossoteusCombatRules;
import org.junit.Test;

public class ColossoteusCombatRulesTest {

    @Test
    public void verticalTargetsNeverStandTheFishOnItsTail() {
        assertEquals(-25, ColossoteusCombatRules.bodyPitch(100, 0, false), 0);
        assertEquals(25, ColossoteusCombatRules.bodyPitch(-100, 0, false), 0);
        assertEquals(-8, ColossoteusCombatRules.bodyPitch(100, 0, true), 0);
        assertEquals(8, ColossoteusCombatRules.bodyPitch(-100, 0, true), 0);
        assertEquals(0, ColossoteusCombatRules.bodyPitch(0, 10, true), 0);
    }

    @Test
    public void biteHasRealReachAndOnlyThreatensTheForwardArc() {
        assertTrue(ColossoteusCombatRules.inBiteArc(5, 2, 0, -90));
        assertFalse(ColossoteusCombatRules.inBiteArc(-5, 2, 0, -90));
        assertFalse(ColossoteusCombatRules.inBiteArc(0, 2, 5, -90));
        assertFalse(ColossoteusCombatRules.inBiteArc(5, 5, 0, -90));
        assertFalse(ColossoteusCombatRules.inBiteArc(7, 0, 0, -90));
        assertTrue(ColossoteusCombatRules.inBiteArc(5, 2, 0, 270));
    }

    @Test
    public void threeHitsInsideEightSecondsTriggerAndResetRangedPressure() {
        ColossoteusCombatRules.RangedPressure p = new ColossoteusCombatRules.RangedPressure();
        assertFalse(p.record(100));
        assertFalse(p.record(140));
        assertTrue(p.record(200));
        assertFalse(p.record(220));
        assertFalse(p.record(240));
        assertTrue(p.record(260));
    }

    @Test
    public void isolatedHitsAndClockRollbackCannotAccumulateForever() {
        ColossoteusCombatRules.RangedPressure p = new ColossoteusCombatRules.RangedPressure();
        assertFalse(p.record(100));
        assertFalse(p.record(261));
        assertFalse(p.record(422));
        assertFalse(p.record(0));
        assertFalse(p.record(40));
        assertTrue(p.record(80));
    }

    @Test
    public void sonarRequiresForwardYawIncludingTheWrapSeam() {
        assertTrue(ColossoteusCombatRules.sonarAligned(20, 0, 0, -90, 0));
        assertTrue(ColossoteusCombatRules.sonarAligned(20, 0, 0, 270, 0));
        assertFalse(ColossoteusCombatRules.sonarAligned(20, 0, 0, 90, 0));
        assertFalse(ColossoteusCombatRules.sonarAligned(20, 0, 0, 0, 0));
        assertFalse(ColossoteusCombatRules.sonarAligned(20, 0, 0, -77, 0));
        assertTrue(ColossoteusCombatRules.sonarAligned(0, 0, -20, -179, 0));
    }

    @Test
    public void sonarAlsoRequiresPitchedAimAndCannotShootStraightUp() {
        assertFalse(ColossoteusCombatRules.sonarAligned(20, 10, 0, -90, 0));
        assertTrue(ColossoteusCombatRules.sonarAligned(20, 10, 0, -90, -25));
        assertFalse(ColossoteusCombatRules.sonarAligned(1, 30, 0, -90, -25));
        assertFalse(ColossoteusCombatRules.sonarAligned(20, -10, 0, -90, -25));
    }

    @Test
    public void sonarCanStartAimingAtSurfaceTargetsButNotImpossibleVerticalAngles() {
        assertTrue(ColossoteusCombatRules.sonarPitchReachable(10, 20));
        assertTrue(ColossoteusCombatRules.sonarPitchReachable(-10, 20));
        assertFalse(ColossoteusCombatRules.sonarPitchReachable(30, 1));
        assertFalse(ColossoteusCombatRules.sonarPitchReachable(-30, 1));
        assertFalse(ColossoteusCombatRules.sonarPitchReachable(20, 20));
        assertEquals(80, ColossoteusCombatRules.SONAR_COOLDOWN);
        assertEquals(40, ColossoteusCombatRules.REENGAGE_PURSUIT);
    }
}
