package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;

import org.junit.Test;

public class VoidWormChainTest {

    @Test
    public void sourceSizeRampAndTailCount() {
        VoidWormChain c = VoidWormChain.create(30, 4);
        assertEquals(30, c.size());
        assertEquals(
            1,
            c.get(0)
                .scale(),
            .00001);
        assertFalse(
            c.get(25)
                .tail());
        assertTrue(
            c.get(26)
                .tail());
        assertEquals(
            (1 + 29F / 30 * .5F) * .85F,
            c.get(29)
                .scale(),
            .00001);
    }

    @Test
    public void planningAndRejectedJoinDoNotConsumeAnySegment() {
        VoidWormChain c = VoidWormChain.create(10, 3);
        VoidWormChain.Node cut = c.get(2);
        assertNull(c.planSplit(cut));
        c.setHealth(cut, 0);
        VoidWormChain.Split split = c.planSplit(cut);
        assertNotNull(split);
        assertEquals(10, c.size());
        assertEquals(7, split.descendants.size());
        assertTrue(c.isFresh(split));
        // No commit corresponds to denied join: same node, injury and membership remain available for retry.
        assertSame(cut, c.get(2));
        assertEquals(0, cut.health(), 0);
    }

    @Test
    public void acceptedAsymmetricSplitUsesRealCountsAndIndependentHealth() {
        VoidWormChain c = VoidWormChain.create(10, 3);
        c.setHealth(c.get(5), 9);
        UUID child = c.get(3).id;
        c.setHealth(c.get(2), 0);
        VoidWormChain.Split split = c.planSplit(c.get(2));
        assertTrue(c.commit(split));
        assertEquals(2, c.size());
        assertEquals(7, split.descendants.size());
        assertEquals(child, split.descendants.get(0).id);
        assertEquals(
            9,
            split.descendants.get(2)
                .health(),
            0);
        assertEquals(
            1,
            split.descendants.get(0)
                .scale(),
            .00001);
        assertFalse(c.commit(split));
    }

    @Test
    public void callbackHealingOrInjuringInvalidatesSplitSnapshot() {
        VoidWormChain c = VoidWormChain.create(10, 3);
        c.setHealth(c.get(2), 0);
        VoidWormChain.Split old = c.planSplit(c.get(2));
        c.setHealth(c.get(7), 2);
        assertFalse(c.isFresh(old));
        assertFalse(c.commit(old));
        VoidWormChain.Split fresh = c.planSplit(c.get(2));
        assertTrue(c.commit(fresh));
        assertEquals(
            2,
            fresh.descendants.get(4)
                .health(),
            0);
    }

    @Test
    public void endCutsNeverInventSegmentsOrHeads() {
        VoidWormChain c = VoidWormChain.create(10, 3);
        c.setHealth(c.get(9), 0);
        VoidWormChain.Split last = c.planSplit(c.get(9));
        assertEquals(0, last.descendants.size());
        assertTrue(c.commit(last));
        assertEquals(9, c.size());
        c.setHealth(c.get(0), 0);
        VoidWormChain.Split first = c.planSplit(c.get(0));
        assertTrue(c.commit(first));
        assertEquals(0, c.size());
        assertEquals(8, first.descendants.size());
    }

    @Test
    public void orphanedOrCopiedNodesCannotChangeAuthority() {
        VoidWormChain c = VoidWormChain.create(3, 1);
        assertFalse(
            c.setHealth(
                c.get(0)
                    .copy(),
                0));
        assertFalse(c.setHealth(new VoidWormChain.Node(UUID.randomUUID(), 30), 0));
        assertEquals(
            30,
            c.get(0)
                .health(),
            0);
        VoidWormChain other = VoidWormChain.create(3, 1);
        c.setHealth(c.get(1), 0);
        assertFalse(other.commit(c.planSplit(c.get(1))));
    }

    @Test
    public void restoreIsBoundedAndRejectsDuplicateIdentities() {
        VoidWormChain c = VoidWormChain.create(Integer.MAX_VALUE, 99);
        assertEquals(64, c.size());
        assertEquals(4, c.tailCount());
        VoidWormChain restored = VoidWormChain.restore(Arrays.asList(c.get(0), null, c.get(0), c.get(1)), 3);
        assertEquals(2, restored.size());
        assertNotSame(c.get(0), restored.get(0));
        assertEquals(c.get(0).id, restored.get(0).id);
        assertEquals(
            0,
            VoidWormChain.restore(new ArrayList<>(), 3)
                .size());
    }

    @Test
    public void regenerationCannotResurrectSeveredPendingSegments() {
        VoidWormChain c = VoidWormChain.create(4, 3);
        c.setHealth(c.get(0), 0);
        c.setHealth(c.get(1), 5);
        c.regenerate();
        assertEquals(
            0,
            c.get(0)
                .health(),
            0);
        assertEquals(
            6,
            c.get(1)
                .health(),
            0);
        assertEquals(
            30,
            c.get(2)
                .health(),
            0);
        c.setHealth(c.get(2), Float.NaN);
        assertEquals(
            30,
            c.get(2)
                .health(),
            0);
    }
}
