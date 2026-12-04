/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelLeafcutterAnt;
import industries.angelic.mobrewind.client.model.ModelLeafcutterAntQueen;
import industries.angelic.mobrewind.common.entity.EntityLeafcutterAnt;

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
        int color = LeafcutterLeafColors.color(a);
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
        WallClingRotation.apply(old, face, progress, yaw, a.isDescending(), a.isChild() ? .25F : .5F);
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
}
