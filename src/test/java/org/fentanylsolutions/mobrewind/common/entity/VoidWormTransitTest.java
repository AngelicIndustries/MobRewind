package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.*;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

import org.junit.Test;

public class VoidWormTransitTest {

    private VoidWormTransit transit() {
        return new VoidWormTransit(Vec3.createVectorHelper(10, 80, 20), Vec3.createVectorHelper(50, 100, 60));
    }

    @Test
    public void headJumpsAtEightAndUnhidesAtTen() {
        VoidWormTransit t = transit();
        for (int i = 0; i < 7; i++) t.advance();
        assertFalse(t.headExited());
        assertEquals(3, t.headTicks());
        t.advance();
        assertTrue(t.headExited());
        assertEquals(2, t.headTicks());
        t.advance();
        t.advance();
        assertEquals(0, t.headTicks());
    }

    @Test
    public void descendantsCascadeEveryFiveTicks() {
        VoidWormTransit t = transit();
        for (int tick = 0; tick < 340; tick++) {
            for (int i = 0; i < 64; i++) {
                assertEquals(tick >= i * 5 + 5, t.segmentExited(i));
                assertTrue(t.segmentTicks(i) >= 0 && t.segmentTicks(i) <= 10);
            }
            assertEquals(tick >= 325, t.finished(64));
            t.advance();
        }
    }

    @Test
    public void savePreservesMidTransitInsteadOfReplaying() {
        VoidWormTransit t = transit();
        for (int i = 0; i < 23; i++) t.advance();
        VoidWormTransit saved = VoidWormTransit.read(t.write());
        assertNotNull(saved);
        assertTrue(saved.headExited());
        assertEquals(t.segmentAge(4), saved.segmentAge(4));
        assertEquals(t.segmentTicks(4), saved.segmentTicks(4));
        assertEquals(100, saved.to.yCoord, 0);
    }

    @Test
    public void malformedEndpointsCannotTeleportIntoInvalidCoordinates() {
        NBTTagCompound n = transit().write();
        n.setDouble("ToX", Double.NaN);
        assertNull(VoidWormTransit.read(n));
        n = transit().write();
        n.setDouble("ToZ", 30000000);
        assertNull(VoidWormTransit.read(n));
        assertNull(VoidWormTransit.read(new NBTTagCompound()));
    }

    @Test
    public void headOnlyTransitStillHasTenTickChoreography() {
        VoidWormTransit t = transit();
        for (int i = 0; i < 9; i++) t.advance();
        assertFalse(t.finished(0));
        t.advance();
        assertTrue(t.finished(0));
    }

    @Test
    public void portalHoldHasAFiniteDeadlineForEverySupportedChainLength() {
        for (int count = 0; count <= 64; count++) {
            VoidWormTransit t = transit();
            int deadline = VoidWormTransit.duration(count);
            assertTrue(deadline >= 10 && deadline <= 325);
            for (int tick = 0; tick < deadline; tick++) {
                assertFalse(t.finished(count));
                t.advance();
            }
            assertTrue(t.finished(count));
            if (count > 0) assertEquals(0, t.segmentTicks(count - 1));
        }
        assertEquals(325, VoidWormTransit.duration(Integer.MAX_VALUE));
    }
}
