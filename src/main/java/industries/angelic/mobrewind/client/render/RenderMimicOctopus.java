/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelMimicOctopus;
import industries.angelic.mobrewind.common.entity.EntityMimicOctopus;
import industries.angelic.mobrewind.common.entity.EntityMimicOctopus.MimicState;

/**
 * Alex's Mobs' mimic octopus renderer: over its own skin it fades between the skins of its disguises, tinted the colour
 * of the block it mimics, with its eyes on top; in guardian form it draws a beam to what it attacks.
 */
@SideOnly(Side.CLIENT)
public final class RenderMimicOctopus extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("mimic_octopus"),
        OVERLAY = texture("mimic_octopus_overlay"), CREEPER = texture("mimic_octopus_creeper"),
        GUARDIAN = texture("mimic_octopus_guardian"), PUFFERFISH = texture("mimic_octopus_pufferfish"),
        MIMICUBE = texture("mimic_octopus_mimicube"), EYES = texture("mimic_octopus_eyes");
    /** Alex's Mobs' {@code OctopusColorRegistry}: each block's tint, else the average colour of its top. */
    private static final Map<Integer, Integer> COLORS = new HashMap<>();

    public RenderMimicOctopus() {
        super(new ModelMimicOctopus(), .4F);
        setRenderPassModel(mainModel);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    private static ResourceLocation skin(MimicState state) {
        switch (state) {
            case CREEPER:
                return CREEPER;
            case GUARDIAN:
                return GUARDIAN;
            case PUFFERFISH:
                return PUFFERFISH;
            case MIMICUBE:
                return MIMICUBE;
            default:
                return OVERLAY;
        }
    }

    static int blockColor(int key) {
        Integer cached = COLORS.get(key);
        if (cached != null) return cached;
        int color = 0xFFFFFF;
        Block block = Block.getBlockById(key >> 4);
        int meta = key & 15;
        try {
            int tint = block.getRenderColor(meta);
            if (tint != 0xFFFFFF) color = tint;
            else color = averageColor(block.getIcon(1, meta));
        } catch (Exception e) {
            if (block.getMapColor(meta) != null) color = block.getMapColor(meta).colorValue;
        }
        COLORS.put(key, color);
        return color;
    }

    /** The average colour of an icon's opaque pixels, read from its texture file. */
    private static int averageColor(IIcon icon) throws Exception {
        String name = icon.getIconName();
        String domain = "minecraft";
        int colon = name.indexOf(':');
        if (colon >= 0) {
            domain = name.substring(0, colon);
            name = name.substring(colon + 1);
        }
        try (InputStream in = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(new ResourceLocation(domain, "textures/blocks/" + name + ".png"))
            .getInputStream()) {
            BufferedImage image = ImageIO.read(in);
            int size = Math.min(image.getWidth(), image.getHeight());
            long r = 0, g = 0, b = 0, count = 0;
            for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                r += argb >> 16 & 255;
                g += argb >> 8 & 255;
                b += argb & 255;
                count++;
            }
            if (count == 0) return 0xFFFFFF;
            return (int) (r / count) << 16 | (int) (g / count) << 8 | (int) (b / count);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        float scale = .9F * (e.isChild() ? .5F : 1);
        GL11.glTranslatef(0, -.02F, 0);
        GL11.glScalef(scale, scale, scale);
    }

    /** Pass 0 the skin it is leaving, 1 the one it takes on, 2 its eyes. */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        EntityMimicOctopus octopus = (EntityMimicOctopus) e;
        if (pass == 2) {
            bindTexture(EYES);
            blend(1, 1, 1, 1);
            return 1;
        }
        if (pass > 2) return -1;
        float trans = octopus.prevTransProgress + (octopus.transProgress - octopus.prevTransProgress) * partial;
        float shift = (octopus.prevColorShiftProgress
            + (octopus.colorShiftProgress - octopus.prevColorShiftProgress) * partial) * .2F;
        float[] start = { 1, 1, 1, 1 }, end = { 1, 1, 1, 1 }, now = { 1, 1, 1, 1 };
        MimicState prev = octopus.getPrevMimicState(), state = octopus.getMimicState();
        if (prev == MimicState.OVERLAY) tint(start, octopus.getPrevMimickedBlock());
        if (state == MimicState.OVERLAY) {
            tint(end, octopus.getMimickedBlock());
            for (int i = 0; i < 4; i++) now[i] = start[i] + (end[i] - start[i]) * shift;
        }
        if (now[3] == 1) now[3] *= .9F + .1F * (float) Math.sin(octopus.ticksExisted * .1F);
        if (pass == 0) {
            if (prev == null) return -1;
            float alpha = 1 - trans * .2F;
            if (prev == state) alpha *= now[3];
            bindTexture(skin(prev));
            blend(now[0], now[1], now[2], alpha);
            return 1;
        }
        bindTexture(skin(state));
        blend(now[0], now[1], now[2], now[3] * trans * .2F);
        return 1;
    }

    private static void tint(float[] rgba, int block) {
        if (block == -1) {
            rgba[3] = 0;
            return;
        }
        int color = blockColor(block);
        rgba[0] = (color >> 16 & 255) / 255F;
        rgba[1] = (color >> 8 & 255) / 255F;
        rgba[2] = (color & 255) / 255F;
    }

    private static void blend(float r, float g, float b, float a) {
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GL11.glAlphaFunc(GL11.GL_GREATER, .003921569F);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glColor4f(r, g, b, a);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            EntityMimicOctopus octopus = (EntityMimicOctopus) e;
            EntityLivingBase target = octopus.getGuardianLaser();
            if (target != null) beam(octopus, target, x, y, z, partial);
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }

    /** A beam from its eyes to the target, warming from purple to yellow as it charges. */
    private void beam(EntityMimicOctopus octopus, EntityLivingBase target, double x, double y, double z,
        float partial) {
        double ox = octopus.prevPosX + (octopus.posX - octopus.prevPosX) * partial,
            oy = octopus.prevPosY + (octopus.posY - octopus.prevPosY) * partial + octopus.getEyeHeight(),
            oz = octopus.prevPosZ + (octopus.posZ - octopus.prevPosZ) * partial;
        double tx = target.prevPosX + (target.posX - target.prevPosX) * partial - ox,
            ty = target.prevPosY + (target.posY - target.prevPosY) * partial + target.height * .5 - oy,
            tz = target.prevPosZ + (target.posZ - target.prevPosZ) * partial - oz;
        float charge = octopus.getLaserAttackAnimationScale(partial), f = charge * charge;
        int r = 64 + (int) (f * 191), g = 32 + (int) (f * 191), b = 128 - (int) (f * 64);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + octopus.getEyeHeight(), z);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        double length = Math.sqrt(tx * tx + ty * ty + tz * tz);
        double hx = -tz / Math.max(1.0E-4, Math.sqrt(tx * tx + tz * tz)) * .1,
            hz = tx / Math.max(1.0E-4, Math.sqrt(tx * tx + tz * tz)) * .1;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA(r, g, b, 200);
        t.addVertex(-hx, 0, -hz);
        t.addVertex(hx, 0, hz);
        t.addVertex(tx + hx, ty, tz + hz);
        t.addVertex(tx - hx, ty, tz - hz);
        double vy = length < 1.0E-4 ? 0 : .1;
        t.addVertex(0, -vy, 0);
        t.addVertex(0, vy, 0);
        t.addVertex(tx, ty + vy, tz);
        t.addVertex(tx, ty - vy, tz);
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glPopMatrix();
    }
}
