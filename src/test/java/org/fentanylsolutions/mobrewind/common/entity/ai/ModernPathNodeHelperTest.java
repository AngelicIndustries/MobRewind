package org.fentanylsolutions.mobrewind.common.entity.ai;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ModernPathNodeHelperTest {

    @Test
    public void acceptsModernWaypointBox() {
        assertTrue(ModernPathNodeHelper.hasReachedNode(0.45F, 0, 0, 0.5D, 4, 0.5D, 0, 4, 0));
    }

    @Test
    public void acceptsNodeCrossedBetweenTicks() {
        assertTrue(ModernPathNodeHelper.hasReachedNode(0.45F, -1, 0, 1, 4, 0, 0, 4, 0));
    }

    @Test
    public void rejectsDistantOrVerticallySeparatedNode() {
        assertFalse(ModernPathNodeHelper.hasReachedNode(0.45F, -1, 2, 1, 4, 2, 0, 4, 0));
        assertFalse(ModernPathNodeHelper.hasReachedNode(0.45F, -1, 0, 1, 6, 0, 0, 4, 0));
    }

    @Test
    public void acceptsLegacyFastOrbitAtFinalNodeOnly() {
        assertFalse(ModernPathNodeHelper.hasReachedNode(0.45F, 0.75D, 0, 0.75D, 4, 0, 0, 4, 0));
        assertTrue(ModernPathNodeHelper.hasReachedFastFinalNode(0.45F, 0.75D, 0, 0.75D, 4, 0, 0, 4, 0));
    }
}
