/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelTransmutationTable;
import industries.angelic.mobrewind.common.block.TileEntityTransmutationTable;

/**
 * Alex's Mobs' transmutation table, block and item: its model turned to face its placer, a slowly pulsing glow over
 * it, and static over its star and portal.
 */
@SideOnly(Side.CLIENT)
public final class RenderTransmutationTable extends TileEntitySpecialRenderer implements IItemRenderer {

    private static final String DIR = "mobrewind:textures/entity/farseer/";
    private static final ResourceLocation TEXTURE = new ResourceLocation(DIR + "transmutation_table.png"),
        OVERLAY = new ResourceLocation(DIR + "transmutation_table_overlay.png"),
        GLOW = new ResourceLocation(DIR + "transmutation_table_glow.png");
    private static final ModelTransmutationTable MODEL = new ModelTransmutationTable(0),
        OVERLAY_MODEL = new ModelTransmutationTable(.01F);
    private static final float SCALE = 1 / 16F;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partial) {
        GL11.glPushMatrix();
        GL11.glTranslated(x + .5, y, z + .5);
        draw(((TileEntityTransmutationTable) tile).ticksExisted + partial, tile.getBlockMetadata());
        GL11.glPopMatrix();
    }

    /** The table standing on the origin, facing as metadata {@code meta} says, {@code age} ticks in. */
    private static void draw(float age, int meta) {
        Minecraft mc = Minecraft.getMinecraft();
        GL11.glPushMatrix();
        GL11.glTranslatef(0, 1.5F, 0);
        GL11.glRotatef(-90 * (meta & 3), 0, 1, 0);
        GL11.glRotatef(180, 1, 0, 0);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        MODEL.animate(age);
        mc.getTextureManager()
            .bindTexture(TEXTURE);
        MODEL.renderPose(SCALE);
        // Its glow, fullbright and added on, pulsing between a quarter and three quarters.
        float lastX = OpenGlHelper.lastBrightnessX, lastY = OpenGlHelper.lastBrightnessY;
        mc.getTextureManager()
            .bindTexture(GLOW);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, .5F + (float) Math.sin(age * .05F) * .25F);
        MODEL.renderPose(SCALE);
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
        // Its star and portal, a hair over, with static on them.
        OVERLAY_MODEL.animate(age);
        mc.getTextureManager()
            .bindTexture(OVERLAY);
        GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
        OVERLAY_MODEL.renderPose(SCALE);
        StaticOverlay.draw(1.1F, () -> OVERLAY_MODEL.renderPose(SCALE));
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        Minecraft mc = Minecraft.getMinecraft();
        float age = mc.theWorld == null ? 0 : mc.theWorld.getTotalWorldTime() % 24000;
        GL11.glPushMatrix();
        switch (type) {
            case EQUIPPED:
            case EQUIPPED_FIRST_PERSON:
                GL11.glTranslatef(.5F, 0, .5F);
                break;
            case ENTITY:
                GL11.glScalef(.5F, .5F, .5F);
                GL11.glTranslatef(0, -.5F, 0);
                break;
            default:
                GL11.glTranslatef(0, -.5F, 0);
        }
        draw(age, 0);
        GL11.glPopMatrix();
    }
}
