package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.fentanylsolutions.mobrewind.client.model.FalconryGloveGeometry;
import org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

/** Source uses a sprite in inventory/ground and a face-UV cuboid only in hand. */
public final class FalconryGloveRenderer implements IItemRenderer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "mobrewind:textures/items/falconry_glove_model.png");

    public boolean handleRenderType(ItemStack s, ItemRenderType t) {
        return t == ItemRenderType.EQUIPPED || t == ItemRenderType.EQUIPPED_FIRST_PERSON;
    }

    public boolean shouldUseRenderHelper(ItemRenderType t, ItemStack s, ItemRendererHelper h) {
        return h == ItemRendererHelper.EQUIPPED_BLOCK;
    }

    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            mc.getTextureManager()
                .bindTexture(TEXTURE);
            GL11.glColor4f(1, 1, 1, 1);
            boolean first = type == ItemRenderType.EQUIPPED_FIRST_PERSON;
            GL11.glTranslatef(
                .5F + (first ? 3.5F : 0) / 16,
                .5F + (first ? 4.25F : 4) / 16,
                .5F + (first ? 1.75F : 5) / 16);
            GL11.glRotatef(-45, 0, 1, 0);
            if (first) GL11.glRotatef(2.25F, 1, 0, 0);
            GL11.glTranslatef(-.5F, -.5F, -.5F);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            for (FalconryGloveGeometry.Face face : FalconryGloveGeometry.HAND.faces) {
                t.setNormal(face.normal[0], face.normal[1], face.normal[2]);
                t.setColorOpaque_F(1, 1, 1);
                for (int i = 0; i < 4; i++) t.addVertexWithUV(
                    face.positions[i * 3] / 16,
                    face.positions[i * 3 + 1] / 16,
                    face.positions[i * 3 + 2] / 16,
                    face.uv[i < 2 ? 0 : 2] / 16,
                    face.uv[i == 0 || i == 3 ? 1 : 3] / 16);
            }
            t.draw();
            if (first && mc.thePlayer != null) {
                EntityBaldEagle a = EntityBaldEagle.perchedOn(mc.thePlayer);
                if (a != null) {
                    GL11.glTranslatef(.5F, .3F, .35F);
                    GL11.glScalef(.5F, .5F, .5F);
                    GL11.glRotatef(-90, 0, 1, 0);
                    RenderBaldEagle.handPass = true;
                    try {
                        RenderManager.instance.renderEntityWithPosYaw(a, 0, 0, 0, 0, 1);
                    } finally {
                        RenderBaldEagle.handPass = false;
                    }
                }
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}
