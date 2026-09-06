package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelMosquitoSpit;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderMosquitoSpit extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        MobRewind.MODID,
        "textures/entity/mosquito_spit.png");
    private final ModelMosquitoSpit model = new ModelMosquitoSpit();

    public RenderMosquitoSpit() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTick) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y + 0.15D, z);
            float renderYaw = interpolateRotation(entity.prevRotationYaw, entity.rotationYaw, partialTick);
            float renderPitch = interpolateRotation(entity.prevRotationPitch, entity.rotationPitch, partialTick);
            GL11.glRotatef(renderYaw - 90, 0, 1, 0);
            GL11.glRotatef(renderPitch, 0, 0, 1);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            bindTexture(TEXTURE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glColor4f(1, 1, 1, 1);
            model.render(entity, 0, 0, 0, 0, 0, 1 / 16F);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    private static float interpolateRotation(float previous, float current, float partialTick) {
        return previous + MathHelper.wrapAngleTo180_float(current - previous) * partialTick;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
