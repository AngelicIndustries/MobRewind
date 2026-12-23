/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Turns a model clinging to a block face onto it: the ground, a wall or the ceiling, blending from the face it held
 * before, as Alex's Mobs' climbers turn in their renderers.
 */
@SideOnly(Side.CLIENT)
final class WallClingRotation {

    private WallClingRotation() {}

    /**
     * Rotates the model onto {@code to}, {@code progress} of the way from {@code from}, about a pivot {@code trans}
     * blocks up (half that on the ceiling); {@code descending} turns it head down on a wall.
     */
    static void apply(ForgeDirection from, ForgeDirection to, float progress, float yaw, boolean descending,
        float trans) {
        apply(from, to, progress, yaw, descending ? 1F : 0F, trans);
    }

    static void apply(ForgeDirection from, ForgeDirection to, float progress, float yaw, float wallTurn, float trans) {
        double[] q = blend(orientation(from, yaw, wallTurn), orientation(to, yaw, wallTurn), progress);
        float pivot = (from == ForgeDirection.UP ? trans * .5F : trans) * (1 - progress)
            + (to == ForgeDirection.UP ? trans * .5F : trans) * progress;
        GL11.glTranslatef(0, pivot, 0);
        double length = Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2]);
        if (length > 1E-8)
            GL11.glRotated(Math.toDegrees(2 * Math.atan2(length, q[3])), q[0] / length, q[1] / length, q[2] / length);
        GL11.glTranslatef(0, -pivot, 0);
    }

    private static double[] axis(double degrees, int axis) {
        double[] q = { 0, 0, 0, Math.cos(Math.toRadians(degrees) * .5) };
        q[axis] = Math.sin(Math.toRadians(degrees) * .5);
        return q;
    }

    private static double[] mul(double[] a, double[] b) {
        return new double[] { a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
            a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
            a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
            a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2] };
    }

    private static double[] orientation(ForgeDirection d, float yaw, float wallTurn) {
        double[] q;
        switch (d) {
            case UP:
                q = mul(mul(axis(180 - yaw, 1), axis(180, 0)), axis(180, 1));
                break;
            case NORTH:
                q = axis(90, 0);
                break;
            case SOUTH:
                q = mul(axis(180, 1), axis(90, 0));
                break;
            case WEST:
                q = mul(axis(90, 0), axis(-90, 2));
                break;
            case EAST:
                q = mul(axis(90, 0), axis(90, 2));
                break;
            default:
                return axis(180 - yaw, 1);
        }
        return wallTurn > 0 && d != ForgeDirection.UP ? mul(q, axis(-180 * wallTurn, 1)) : q;
    }

    /** Shortest-arc normalized interpolation, including a wall-to-opposite-wall transition. */
    private static double[] blend(double[] a, double[] b, float t) {
        double dot = 0, norm = 0;
        for (int i = 0; i < 4; i++) dot += a[i] * b[i];
        double sign = dot < 0 ? -1 : 1;
        double[] q = new double[4];
        for (int i = 0; i < 4; i++) {
            q[i] = a[i] * (1 - t) + b[i] * sign * t;
            norm += q[i] * q[i];
        }
        norm = Math.sqrt(norm);
        for (int i = 0; i < 4; i++) q[i] /= norm;
        return q;
    }
}
