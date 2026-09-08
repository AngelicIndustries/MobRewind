package org.fentanylsolutions.mobrewind.client.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class KangarooLookRotationTest {

    @Test
    public void fullTurnsDoNotBecomeHalfTurnsAcrossHeadAndNeck() {
        ModelKangaroo model = new ModelKangaroo();
        for (int turns = -8; turns <= 8; turns++) {
            model.resetToDefaultPose();
            model.applyLookRotation(360 * turns, 0);
            assertEquals(0, model.head.rotateAngleY, 1E-6);
            assertEquals(0, model.neck.rotateAngleY, 1E-6);
        }
    }

    @Test
    public void equivalentHeadingsHaveTheSamePoseAndSourceWeights() {
        ModelKangaroo model = new ModelKangaroo();
        for (int yaw = -170; yaw <= 170; yaw += 10) for (int turns = -4; turns <= 4; turns++) {
            model.resetToDefaultPose();
            model.applyLookRotation(yaw + 360 * turns, 30);
            assertEquals(Math.toRadians(yaw * .35), model.head.rotateAngleY, 1E-6);
            assertEquals(Math.toRadians(yaw * .15), model.neck.rotateAngleY, 1E-6);
            assertEquals(Math.toRadians(30 * .65), model.head.rotateAngleX, 1E-6);
        }
    }

    @Test
    public void crossingZeroUsesTheShortDifference() {
        ModelKangaroo model = new ModelKangaroo();
        model.applyLookRotation(359, 0);
        assertEquals(Math.toRadians(-.5), model.head.rotateAngleY + model.neck.rotateAngleY, 1E-6);
        model.resetToDefaultPose();
        model.applyLookRotation(-359, 0);
        assertEquals(Math.toRadians(.5), model.head.rotateAngleY + model.neck.rotateAngleY, 1E-6);
    }
}
