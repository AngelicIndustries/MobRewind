/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.entity.EntityBlueJay;

/**
 * Alex's Mobs' blue jay song lights up the monsters within 64 blocks across for a minute with a blue glowing outline
 * seen through walls. 1.7.10 has no glowing, so they are drawn again over the world as see-through blue silhouettes
 * while a jay nearby is still at it.
 */
@SideOnly(Side.CLIENT)
public final class BlueJaySongHighlight {

    private static final double RANGE = 64;
    private static final float[] BLUE = { .25F, .55F, 1, .45F };
    private boolean drawing;

    @SubscribeEvent
    public void renderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (drawing || mc.theWorld == null) return;
        List<EntityBlueJay> jays = new ArrayList<>();
        for (Object o : mc.theWorld.loadedEntityList)
            if (o instanceof EntityBlueJay && ((EntityBlueJay) o).isMakingMonstersBlue()) jays.add((EntityBlueJay) o);
        if (jays.isEmpty()) return;
        List<EntityLivingBase> lit = new ArrayList<>();
        for (Object o : mc.theWorld.loadedEntityList) {
            if (!(o instanceof IMob) || !(o instanceof EntityLivingBase) || !((Entity) o).isEntityAlive()) continue;
            Entity e = (Entity) o;
            for (EntityBlueJay jay : jays)
                if (Math.abs(e.posX - jay.posX) <= RANGE && Math.abs(e.posZ - jay.posZ) <= RANGE) {
                    lit.add((EntityLivingBase) e);
                    break;
                }
        }
        if (lit.isEmpty()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        drawing = true;
        try {
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            boolean lightmap = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            begin();
            try {
                for (EntityLivingBase e : lit) draw(e, event.partialTicks);
            } finally {
                end();
                OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
                if (lightmap) GL11.glEnable(GL11.GL_TEXTURE_2D);
                OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            }
        } finally {
            drawing = false;
            state.restore();
        }
    }

    /** Its renderer alone, without the shadow or flames the render manager adds, which would come out blue too. */
    private static void draw(EntityLivingBase e, float partial) {
        Render render = RenderManager.instance.getEntityRenderObject(e);
        if (render == null) return;
        double x = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial - RenderManager.renderPosX,
            y = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial - RenderManager.renderPosY,
            z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial - RenderManager.renderPosZ;
        float yaw = e.prevRotationYaw + (e.rotationYaw - e.prevRotationYaw) * partial;
        GL11.glColor4f(1, 1, 1, 1);
        render.doRender(e, x, y, z, yaw, partial);
    }

    /**
     * The blue in place of each texel's colour on the base texture unit, keeping its cutout, half see-through, over
     * whatever is in front, whatever each renderer binds or lights.
     */
    private static void begin() {
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        java.nio.FloatBuffer color = org.lwjgl.BufferUtils.createFloatBuffer(4);
        color.put(BLUE)
            .flip();
        GL11.glTexEnv(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_COLOR, color);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL13.GL_COMBINE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_RGB, GL11.GL_REPLACE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_RGB, GL13.GL_CONSTANT);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_RGB, GL11.GL_SRC_COLOR);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_ALPHA, GL11.GL_MODULATE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_ALPHA, GL11.GL_TEXTURE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_ALPHA, GL11.GL_SRC_ALPHA);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE1_ALPHA, GL13.GL_CONSTANT);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND1_ALPHA, GL11.GL_SRC_ALPHA);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthFunc(GL11.GL_ALWAYS);
        GL11.glDepthMask(false);
    }

    private static void end() {
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
    }
}
