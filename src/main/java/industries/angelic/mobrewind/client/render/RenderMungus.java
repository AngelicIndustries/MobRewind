/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import java.util.Locale;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StringUtils;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import industries.angelic.mobrewind.api.mungus.MungusRegistry;
import industries.angelic.mobrewind.client.model.ModelMungus;
import industries.angelic.mobrewind.common.entity.EntityMungus;

public final class RenderMungus extends RenderLiving {

    private static final ResourceLocation BASE = texture("mungus"), SACK = texture("mungus_sack"),
        GHOST = texture("mungus_beam_overlay"), SHOES = texture("mungus_shoes"), BEAM = texture("mungus_beam");
    private final ModelMungus model;
    private final RenderBlocks blocks = new RenderBlocks();

    public RenderMungus() {
        super(new ModelMungus(0), .5F);
        model = (ModelMungus) mainModel;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return BASE;
    }

    public static boolean drip(EntityMungus mob) {
        return mob.hasCustomNameTag() && StringUtils.stripControlCodes(mob.getCustomNameTag())
            .toLowerCase(Locale.ROOT)
            .contains("drip");
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        if (drip((EntityMungus) e)) GL11.glTranslatef(0, e.isChild() ? -.075F : -.15F, 0);
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float partial) {
        if (((EntityMungus) e).isReverting()) yaw += (float) (Math.cos(e.ticksExisted * 3.25) * Math.PI * .4);
        if (e.deathTime > 0) {
            GL11.glRotatef(180 - yaw, 0, 1, 0);
            float f = Math.min(1, MathHelper.sqrt_float((e.deathTime + partial - 1) / 20 * 1.6F));
            GL11.glRotatef(-90 * f, 1, 0, 0);
        } else super.rotateCorpse(e, age, yaw, partial);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        try {
            super.doRender(e, x, y, z, yaw, partial);
            if (!e.isInvisible()) beam((EntityMungus) e, x, y, z, partial);
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
            state.restore();
        }
    }

    @Override
    protected void renderModel(EntityLivingBase e, float limb, float amount, float age, float yaw, float pitch,
        float scale) {
        super.renderModel(e, limb, amount, age, yaw, pitch, scale);
        if (e.isInvisible()) return;
        EntityMungus mob = (EntityMungus) e;
        GlStateSnapshot state = GlStateSnapshot.capture();
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_CULL_FACE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            AngelicaShaderCompat.emissive(() -> {
                bindTexture(SACK);
                GL11.glColor4f(1, 1, 1, .75F + (MathHelper.cos(age * .2F) + 1) * .125F);
                model.render(e, limb, amount, age, yaw, pitch, scale);
                if (mob.getBeamTarget() != null) {
                    GL11.glDepthFunc(GL11.GL_EQUAL);
                    GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
                    bindTexture(GHOST);
                    GL11.glColor4f(1, 1, 1, .75F + (MathHelper.cos(age) + 1) * .125F);
                    model.render(e, limb, amount, age, yaw, pitch, scale);
                }
            });
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
            state.restore();
        }
        if (drip(mob)) {
            state = GlStateSnapshot.capture();
            try {
                GL11.glDisable(GL11.GL_CULL_FACE);
                bindTexture(SHOES);
                model.renderShoes();
                model.render(e, limb, amount, age, yaw, pitch, scale);
            } finally {
                model.postRenderShoes();
                state.restore();
            }
        }
        mushrooms(mob, scale);
    }

    private void mushrooms(EntityMungus mob, float scale) {
        MungusRegistry.Mushroom m = mob.getMushroom();
        int count = mob.getMushroomCount();
        if (m == null || count == 0) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_CULL_FACE);
            bindTexture(TextureMap.locationBlocksTexture);
            if (mob.isChild()) {
                GL11.glScalef(.5F, .5F, .5F);
                GL11.glTranslatef(0, 1.5F, 0);
            }
            model.root.postRender(scale);
            model.body.postRender(scale);
            if (count >= 2 || count == 1 && !mob.isAltOrder()) mushroom(m, .2F, -1.4F, .15F, 0);
            if (count >= 2 || count == 1 && mob.isAltOrder()) mushroom(m, -.2F, -1.5F, -.2F, 0);
            if (count >= 3) mushroom(m, .76F, -.4F, .1F, 90);
            if (count >= 4) mushroom(m, -.76F, -1, .1F, -60);
            if (count >= 5) mushroom(m, -.76F, -.1F, .1F, -100);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    private void mushroom(MungusRegistry.Mushroom m, float x, float y, float z, float angle) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(x, y, z);
            GL11.glRotatef(angle, 0, 0, 1);
            GL11.glScalef(-1, -1, 1);
            // Native item block rendering already centers its 0..1 block at -.5 on each axis.
            blocks.renderBlockAsItem(m.block, m.metadata, 1);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void beam(EntityMungus mob, double x, double y, double z, float partial) {
        ChunkCoordinates p = mob.getBeamTarget();
        if (p == null) return;
        double ox = mob.lastTickPosX + (mob.posX - mob.lastTickPosX) * partial,
            oy = mob.lastTickPosY + (mob.posY - mob.lastTickPosY) * partial,
            oz = mob.lastTickPosZ + (mob.posZ - mob.lastTickPosZ) * partial;
        double eye = mob.isChild() ? .555 : 1.13, dx = p.posX + .5 - ox, dy = p.posY + .15 - oy - eye,
            dz = p.posZ + .5 - oz, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1E-5 || len > 33) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y + eye, z);
            GL11.glRotatef((float) (90 - Math.atan2(dz, dx) * 180 / Math.PI), 0, 1, 0);
            GL11.glRotatef((float) (Math.acos(Math.max(-1, Math.min(1, dy / len))) * 180 / Math.PI), 1, 0, 0);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDepthMask(true);
            bindTexture(BEAM);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            double v = -1 - ((mob.worldObj.getTotalWorldTime() + partial) * .15 % 1), end = len * .5 + v;
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setBrightness(15728880);
            t.setColorRGBA_F(1, 1, 1, 1);
            t.addVertexWithUV(-.4, len, 0, .4999, end);
            t.addVertexWithUV(-.4, 0, 0, .4999, v);
            t.addVertexWithUV(.4, 0, 0, 0, v);
            t.addVertexWithUV(.4, len, 0, 0, end);
            t.addVertexWithUV(0, len, .4, .4999, end);
            t.addVertexWithUV(0, 0, .4, .4999, v);
            t.addVertexWithUV(0, 0, -.4, 0, v);
            t.addVertexWithUV(0, len, -.4, 0, end);
            double c = .8 / Math.sqrt(2), frame = mob.ticksExisted % 4 > 1 ? .5 : 0;
            t.addVertexWithUV(-c, len, c, .5, frame + .5);
            t.addVertexWithUV(c, len, c, 1, frame + .5);
            t.addVertexWithUV(c, len, -c, 1, frame);
            t.addVertexWithUV(-c, len, -c, .5, frame);
            t.draw();
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}
