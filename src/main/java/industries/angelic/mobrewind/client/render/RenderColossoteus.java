package industries.angelic.mobrewind.client.render;

import net.minecraft.client.model.ModelSquid;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import com.geckolib.renderer.GeoEntityRenderer;

import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.client.model.ModelColossoteus;
import industries.angelic.mobrewind.common.entity.ColossoteusRig;
import industries.angelic.mobrewind.common.entity.EntityColossoteus;
import industries.angelic.mobrewind.common.entity.EntityColossoteusPart;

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
        if (ColossoteusRig.get() != null) {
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
                    "The Thalassophobia jar is missing, so the Colossoteus is drawn as a placeholder. Put Thalassophobia-forge-1.20.1-1.7.2.jar in the mods folder and restart.");
            }
            missingAssets.setRenderManager(RenderManager.instance);
            missingAssets.doRender(entity, x, y, z, yaw, partialTicks);
        }
    }
}
