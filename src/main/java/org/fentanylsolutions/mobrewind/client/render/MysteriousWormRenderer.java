/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.fentanylsolutions.mobrewind.client.model.ModelMysteriousWorm;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

/** Source five-part animated item and JSON display transforms, including GUI/NEI rather than its atlas sprite. */
public final class MysteriousWormRenderer implements IItemRenderer {

    private final ModelMysteriousWorm model = new ModelMysteriousWorm();
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "mobrewind:textures/items/mysterious_worm_model.png");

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
    public void renderItem(ItemRenderType type, ItemStack s, Object... data) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            if (type == ItemRenderType.INVENTORY) {
                GL11.glTranslatef(8, 8, 0);
                GL11.glScalef(16, -16, 16);
                display(10, 11, 0, 30, 45, .8F);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            } else if (type == ItemRenderType.ENTITY) display(3, 8, 5, 0, 0, .5F);
            else {
                GL11.glTranslatef(.5F, .5F, .5F);
                GL11.glRotatef(-45, 0, 1, 0);
                if (type == ItemRenderType.EQUIPPED_FIRST_PERSON) display(3, 15, -9, 0, 220, .8F);
                else display(-5, 5, 10, 75, 180, .6F);
            }
            GL11.glTranslatef(-.5F, -2.5F, -.5F);
            GL11.glRotatef(-180, 0, 1, 0);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
            GL11.glColor4f(1, 1, 1, 1);
            Minecraft mc = Minecraft.getMinecraft();
            mc.getTextureManager()
                .bindTexture(TEXTURE);
            model.animateStack(
                mc.thePlayer == null ? (Minecraft.getSystemTime() % 1000000) / 50F : mc.thePlayer.ticksExisted);
            for (com.github.alexthe666.citadel.client.model.basic.BasicModelPart part : model.parts())
                part.render(.0625F);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    private void display(float x, float y, float z, float pitch, float yaw, float scale) {
        GL11.glTranslatef(x / 16, y / 16, z / 16);
        GL11.glRotatef(pitch, 1, 0, 0);
        GL11.glRotatef(yaw, 0, 1, 0);
        GL11.glScalef(scale, scale, scale);
    }
}
