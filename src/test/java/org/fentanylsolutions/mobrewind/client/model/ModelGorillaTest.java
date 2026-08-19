package org.fentanylsolutions.mobrewind.client.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ModelGorillaTest {

    @Test
    public void mountedBabyDoesNotReceiveSyntheticWalkAnimation() {
        assertEquals(0, ModelGorilla.mountedLocomotionAmount(true, 0.9763751F), 0);
        assertEquals(0.9763751F, ModelGorilla.mountedLocomotionAmount(false, 0.9763751F), 0);
    }
}
