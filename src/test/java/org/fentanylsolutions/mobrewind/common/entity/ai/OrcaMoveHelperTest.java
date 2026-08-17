package org.fentanylsolutions.mobrewind.common.entity.ai;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class OrcaMoveHelperTest {

    @Test
    public void angleChangesAreLimitedAndWrapAcrossOneEighty() {
        assertEquals(10, OrcaMoveHelper.limitAngle(0, 90, 10), 0);
        assertEquals(-10, OrcaMoveHelper.limitAngle(0, -90, 10), 0);
        assertEquals(180, OrcaMoveHelper.limitAngle(170, -170, 10), 0);
        assertEquals(-180, OrcaMoveHelper.limitAngle(-170, 170, 10), 0);
    }
}
