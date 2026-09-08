package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class VoidWormDamageVisualTest {

    @Test
    public void healthyDescendantsClearInheritedDeathAfterRebinding() {
        assertEquals(0, EntityVoidWormPart.inheritedDeathTime(19, 0, true));
    }

    @Test
    public void livingPartsStillFollowActualParentDeath() {
        for (int age = 0; age <= 100; age++) {
            assertEquals(age, EntityVoidWormPart.inheritedDeathTime(19, age, true));
        }
    }

    @Test
    public void severedPartKeepsItsOwnDeathAnimation() {
        assertEquals(19, EntityVoidWormPart.inheritedDeathTime(19, 0, false));
        assertEquals(20, EntityVoidWormPart.inheritedDeathTime(19, 20, false));
    }

    @Test
    public void deathVisualCanBeClearedThenInheritedAgain() {
        int age = EntityVoidWormPart.inheritedDeathTime(19, 0, true);
        assertEquals(0, age);
        age = EntityVoidWormPart.inheritedDeathTime(age, 1, true);
        assertEquals(1, age);
        assertEquals(0, EntityVoidWormPart.inheritedDeathTime(age, 0, true));
    }
}
