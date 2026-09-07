/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.mobrewind.client.model.ModelLeafcutterAnt;
import org.fentanylsolutions.mobrewind.client.model.ModelLeafcutterAntQueen;
import org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderLeafcutterAnt extends RenderLiving {

    private final ModelLeafcutterAnt worker = new ModelLeafcutterAnt();
    private final ModelLeafcutterAntQueen queen = new ModelLeafcutterAntQueen();
    private static final ResourceLocation NORMAL = texture("leafcutter_ant"), ANGRY = texture("leafcutter_ant_angry"),
        QUEEN = texture("leafcutter_ant_queen"), QUEEN_ANGRY = texture("leafcutter_ant_queen_angry");
    private static final ResourceLocation[] LEAVES = { texture("leafcutter_ant_leaf_0"),
        texture("leafcutter_ant_leaf_1"), texture("leafcutter_ant_leaf_2") };
    private GlStateSnapshot leafState;

    public RenderLeafcutterAnt() {
        super(new ModelLeafcutterAnt(), .25F);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/leafcutter/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityLeafcutterAnt a = (EntityLeafcutterAnt) e;
        return a.isQueen() ? (a.getRemainingPersistentAngerTime() > 0 ? QUEEN_ANGRY : QUEEN)
            : (a.getRemainingPersistentAngerTime() > 0 ? ANGRY : NORMAL);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        mainModel = ((EntityLeafcutterAnt) e).isQueen() ? queen : worker;
        setRenderPassModel(mainModel);
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            restoreLeaf();
            state.restore();
        }
    }

    private void restoreLeaf() {
        if (leafState != null) {
            leafState.restore();
            leafState = null;
        }
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        restoreLeaf();
        EntityLeafcutterAnt a = (EntityLeafcutterAnt) e;
        if (pass != 0 || e.isInvisible() || a.isQueen() || !a.hasLeaf()) return -1;
        leafState = GlStateSnapshot.capture();
        bindTexture(LEAVES[Math.floorMod(e.getEntityId(), 3)]);
        Block b = a.getHarvestedBlock();
        ChunkCoordinates p = a.getHarvestedPos();
        int color = Blocks.leaves.getRenderColor(3);
        if (b != null && p != null) color = e.worldObj.blockExists(p.posX, p.posY, p.posZ)
            ? b.colorMultiplier(e.worldObj, p.posX, p.posY, p.posZ)
            : b.getRenderColor(a.getHarvestedMeta());
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
        return 1;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float partial) {
        return -1;
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float partial) {
        EntityLeafcutterAnt a = (EntityLeafcutterAnt) e;
        ForgeDirection face = a.getAttachmentFacing(), old = a.getPreviousAttachment();
        float progress = 1 - MathHelper.clamp_float(
            a.prevAttachChangeProgress + (a.attachChangeProgress - a.prevAttachChangeProgress) * partial,
            0,
            1);
        float trans = a.isChild() ? .25F : .5F;
        double[] q = blend(orientation(old, yaw, a.isDescending()), orientation(face, yaw, a.isDescending()), progress);
        float pivot = (old == ForgeDirection.UP ? trans * .5F : trans) * (1 - progress)
            + (face == ForgeDirection.UP ? trans * .5F : trans) * progress;
        GL11.glTranslatef(0, pivot, 0);
        double length = Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2]);
        if (length > 1E-8)
            GL11.glRotated(Math.toDegrees(2 * Math.atan2(length, q[3])), q[0] / length, q[1] / length, q[2] / length);
        GL11.glTranslatef(0, -pivot, 0);
        if (e.deathTime > 0) {
            float amount = Math.min(1, MathHelper.sqrt_float((e.deathTime + partial - 1) / 20 * 1.6F));
            GL11.glRotatef(amount * getDeathMaxRotation(e), 0, 0, 1);
        } else if (a.hasCustomNameTag()) {
            String name = a.getCustomNameTag()
                .replaceAll("\\u00a7.", "");
            if ("Dinnerbone".equals(name) || "Grumm".equals(name)) {
                GL11.glTranslatef(0, e.height + .1F, 0);
                GL11.glRotatef(180, 0, 0, 1);
            }
        }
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

    private static double[] orientation(ForgeDirection d, float yaw, boolean descending) {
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
        return descending && d != ForgeDirection.UP ? mul(q, axis(-180, 1)) : q;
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
