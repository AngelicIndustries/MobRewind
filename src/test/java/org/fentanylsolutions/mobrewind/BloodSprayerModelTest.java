package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import org.fentanylsolutions.mobrewind.client.model.BloodSprayerGeometry;
import org.junit.Test;

public class BloodSprayerModelTest {

    @Test
    public void bothModelsHaveFiveClosedCuboidsWithOutwardWinding() {
        for (BloodSprayerGeometry model : new BloodSprayerGeometry[] { BloodSprayerGeometry.FULL,
            BloodSprayerGeometry.EMPTY }) {
            assertEquals(30, model.faces.size());
            for (BloodSprayerGeometry.Face face : model.faces) {
                float[] p = face.positions;
                float ax = p[3] - p[0], ay = p[4] - p[1], az = p[5] - p[2];
                float bx = p[6] - p[0], by = p[7] - p[1], bz = p[8] - p[2];
                float dot = (ay * bz - az * by) * face.normal[0] + (az * bx - ax * bz) * face.normal[1]
                    + (ax * by - ay * bx) * face.normal[2];
                assertTrue("outward non-degenerate face", dot > 0);
                for (float uv : face.uv)
                    assertTrue("JSON UV normalized to 16, not 32 texture pixels", uv >= 0 && uv <= 16);
            }
        }
    }

    @Test
    public void emptyReservoirShrinksAndUsesItsOwnUvs() {
        assertArrayEquals(
            new float[] { 10, 13, 5, 10, 9, 5, 6, 9, 5, 6, 13, 5 },
            BloodSprayerGeometry.FULL.faces.get(12).positions,
            0);
        assertArrayEquals(
            new float[] { 9, 11, 5, 9, 9, 5, 7, 9, 5, 7, 11, 5 },
            BloodSprayerGeometry.EMPTY.faces.get(12).positions,
            0);
        assertArrayEquals(new float[] { 4, 11.5F, 6, 13.5F }, BloodSprayerGeometry.FULL.faces.get(12).uv, 0);
        assertArrayEquals(new float[] { 4, 11.5F, 5, 12.5F }, BloodSprayerGeometry.EMPTY.faces.get(12).uv, 0);
    }
}
