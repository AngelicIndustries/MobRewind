/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Eleven original transparent shard sprites, independently offset and extruded like native handheld items. */
public final class ShatteredCarverRenderer implements IItemRenderer {

    private final IIcon[] shards = new IIcon[11];

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre e) {
        if (e.map.getTextureType() == 1) for (int i = 0; i < shards.length; i++)
            shards[i] = e.map.registerIcon("mobrewind:dimensional_carver_shards/" + i);
    }

    @Override
    public boolean handleRenderType(ItemStack s, ItemRenderType t) {
        return t != ItemRenderType.FIRST_PERSON_MAP;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType t, ItemStack s, ItemRendererHelper h) {
        return h == ItemRendererHelper.ENTITY_ROTATION || h == ItemRendererHelper.ENTITY_BOBBING
            || h == ItemRendererHelper.EQUIPPED_BLOCK;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            Minecraft mc = Minecraft.getMinecraft();
            mc.getTextureManager()
                .bindTexture(TextureMap.locationItemsTexture);
            float tick = mc.thePlayer == null ? (Minecraft.getSystemTime() % 1000000) / 50F : mc.thePlayer.ticksExisted;
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
            if (type == ItemRenderType.INVENTORY) {
                GL11.glTranslatef(8, 8, 0);
                GL11.glScalef(16, -16, 16);
            } else if (type == ItemRenderType.ENTITY) {
                GL11.glTranslatef(0, .125F, 0);
                GL11.glScalef(.5F, .5F, .5F);
            } else {
                GL11.glTranslatef(.5F, .5F, .5F);
                GL11.glRotatef(-45, 0, 1, 0);
                GL11.glRotatef(-45, 0, 0, 1);
            }
            if (type != ItemRenderType.ENTITY)
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glTranslatef(-.5F, -.5F, 0);
            for (int i = 0; i < shards.length; i++) {
                IIcon icon = shards[i];
                if (icon == null) continue;
                GL11.glPushMatrix();
                GL11.glTranslated(
                    Math.sin(tick * .15 + i) * .035,
                    -Math.cos(tick * .15 + i) * .035,
                    Math.cos(tick * .15 + i * .5 + Math.PI / 2) * .025);
                ItemRenderer.renderItemIn2D(
                    Tessellator.instance,
                    icon.getMaxU(),
                    icon.getMinV(),
                    icon.getMinU(),
                    icon.getMaxV(),
                    icon.getIconWidth(),
                    icon.getIconHeight(),
                    .0625F);
                GL11.glPopMatrix();
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}
