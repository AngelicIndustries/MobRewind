/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A drooping rope from the current origin to an offset, as modern's leash and Alex's Mobs' reins and vines draw it:
 * 24 segments in two alternating colours, a ribbon seen from both sides, sagging toward its lower end.
 */
@SideOnly(Side.CLIENT)
public final class RopeStrip {

    private RopeStrip() {}

    /**
     * Where a holder holds a rope, as modern's {@code getRopeHoldPosition}: by a player's right hand or a mob's left,
     * a block below the top of its head, a little ahead of its body or behind while sneaking.
     */
    public static double[] holdPosition(EntityLivingBase holder, float partial) {
        double yaw = Math
            .toRadians(holder.prevRenderYawOffset + (holder.renderYawOffset - holder.prevRenderYawOffset) * partial);
        double side = holder instanceof EntityPlayer ? -.22 : .22, ahead = holder.isSneaking() ? -.2 : .07;
        double feet = holder.lastTickPosY + (holder.posY - holder.lastTickPosY) * partial - holder.yOffset;
        return new double[] {
            holder.lastTickPosX + (holder.posX - holder.lastTickPosX) * partial
                + side * Math.cos(yaw)
                - ahead * Math.sin(yaw),
            feet + holder.height - 1,
            holder.lastTickPosZ + (holder.posZ - holder.lastTickPosZ) * partial
                + side * Math.sin(yaw)
                + ahead * Math.cos(yaw) };
    }

    public static void draw(float dx, float dy, float dz, float width, float[] light, float[] dark) {
        float across = MathHelper.sqrt_float(dx * dx + dz * dz);
        float perp = across > 0 ? .025F / 2 / across : 0, px = dz * perp, pz = dx * perp;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        for (int pass = 0; pass < 2; pass++) {
            t.startDrawing(GL11.GL_TRIANGLE_STRIP);
            for (int k = 0; k <= 24; k++) {
                int i = pass == 0 ? k : 24 - k;
                float[] color = i % 2 == (pass == 1 ? 1 : 0) ? dark : light;
                t.setColorRGBA_F(color[0], color[1], color[2], 1);
                float f = i / 24F;
                float sx = dx * f, sy = dy > 0 ? dy * f * f : dy - dy * (1 - f) * (1 - f), sz = dz * f;
                t.addVertex(sx - px, sy + width, sz + pz);
                t.addVertex(sx + px, sy, sz - pz);
            }
            t.draw();
        }
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_CULL_FACE);
    }
}
