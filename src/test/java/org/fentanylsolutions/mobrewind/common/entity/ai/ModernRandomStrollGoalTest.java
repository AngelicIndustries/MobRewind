package org.fentanylsolutions.mobrewind.common.entity.ai;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ModernRandomStrollGoalTest {

    @Test
    public void convertsModernIntervalsToLegacySchedulerPolls() {
        assertEquals(17, ModernRandomStrollGoal.toLegacyExecutionChance(50));
        assertEquals(40, ModernRandomStrollGoal.toLegacyExecutionChance(120));
    }
}
