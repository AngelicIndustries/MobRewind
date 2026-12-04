/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Alex's Mobs' static, as its farseer and transmutation table wear it: without modern's shaders, the static texture
 * scrolled down and across shapes already drawn, in steps, added on, fullbright.
 */
@SideOnly(Side.CLIENT)
public final class StaticOverlay {

    private static final ResourceLocation STATIC = new ResourceLocation("mobrewind:textures/entity/farseer/static.png");

    private StaticOverlay() {}

    /** Static over what {@code shapes} draws again, as Alex's Mobs' {@code setupStaticTexturing(scale, 12)}. */
    public static void draw(float scale, Runnable shapes) {
        long i = Minecraft.getSystemTime() * 12;
        float across = (i % 30000L) / 30000F, step = (float) Math.floor((i % 3000L) / 3000F * 4),
            wobble = (float) Math.sin(i / 30000F) * .05F;
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(STATIC);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glDepthMask(false);
        GL11.glColor4f(.5F, .5F, .5F, 1);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glTranslatef(across, step * .25F + wobble, 0);
        GL11.glScalef(scale * 1.5F, scale * .25F, scale);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        shapes.run();
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
    }
}
