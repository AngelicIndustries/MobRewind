package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.model.ModelSquid;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelColossoteus;
import org.fentanylsolutions.mobrewind.common.entity.EntityColossoteus;
import org.fentanylsolutions.mobrewind.common.entity.EntityColossoteusPart;
import org.fentanylsolutions.mobrewind.thirdparty.ThirdPartyAssets;

import com.geckolib.cache.GeckoLibResources;
import com.geckolib.renderer.GeoEntityRenderer;

public final class RenderColossoteus extends GeoEntityRenderer<EntityColossoteus> {

    private boolean warned;
    private final RenderLiving missingAssets = new RenderLiving(new ModelSquid(), 3) {

        @Override
        protected ResourceLocation getEntityTexture(Entity entity) {
            return new ResourceLocation("textures/entity/squid.png");
        }

        @Override
        protected void preRenderCallback(EntityLivingBase entity, float partial) {
            org.lwjgl.opengl.GL11.glScalef(3, 3, 3);
        }
    };

    public RenderColossoteus() {
        super(new ModelColossoteus(), 5);
    }

    @Override
    public void doRender(EntityLivingBase entity, double x, double y, double z, float yaw, float partialTicks) {
        ((EntityColossoteus) entity).diagnostics.frame(x, y, z, yaw, partialTicks);
        if (ThirdPartyAssets.has("thalassophobia") && GeckoLibResources.getBakedAnimations()
            .cache()
            .containsKey(ModelColossoteus.KEY)
            && GeckoLibResources.getBakedModels()
                .cache()
                .containsKey(ModelColossoteus.KEY)) {
            warned = false;
            super.doRender(entity, x, y, z, yaw, partialTicks);
            if (RenderManager.debugBoundingBox && !entity.isInvisible()) {
                com.geckolib.renderer.base.GlStateSnapshot state = com.geckolib.renderer.base.GlStateSnapshot.capture();
                try {
                    org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_TEXTURE_2D);
                    org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_LIGHTING);
                    double px = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks;
                    double py = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks;
                    double pz = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks;
                    for (EntityColossoteusPart part : ((EntityColossoteus) entity).getBodyParts())
                        if (part.canBeCollidedWith()) RenderGlobal.drawOutlinedBoundingBox(
                            part.boundingBox.getOffsetBoundingBox(x - px, y - py, z - pz),
                            0x66FFFF);
                } finally {
                    state.restore();
                }
            }
        } else {
            if (!warned) {
                warned = true;
                MobRewind.LOG.warn(
                    "Colossoteus original assets are unavailable; showing a vanilla placeholder. Put the Thalassophobia jar in third-party/mods and reload resources (F3+T).");
            }
            missingAssets.setRenderManager(RenderManager.instance);
            missingAssets.doRender(entity, x, y, z, yaw, partialTicks);
        }
    }
}
