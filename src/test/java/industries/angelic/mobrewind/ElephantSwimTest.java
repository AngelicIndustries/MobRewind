package industries.angelic.mobrewind;

import static org.junit.Assert.*;

import org.junit.Test;

import industries.angelic.mobrewind.common.entity.ai.ElephantGoals;

public class ElephantSwimTest {

    @Test
    public void floatDepthScalesWithNormalTuskedAndBabyBodies() {
        assertEquals(2.45, ElephantGoals.Swim.targetDepth(3.5F), 1E-6);
        assertEquals(2.625, ElephantGoals.Swim.targetDepth(3.75F), 1E-6);
        assertEquals(1.225, ElephantGoals.Swim.targetDepth(1.75F), 1E-6);
        for (float height : new float[] { 1.75F, 3.5F, 3.75F }) {
            assertTrue(ElephantGoals.Swim.targetDepth(height) > height * .5);
            assertTrue(ElephantGoals.Swim.targetDepth(height) < height * .85);
        }
    }
}
