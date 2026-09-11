package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.common.entity.EntityColossoteusFossil;
import org.fentanylsolutions.mobrewind.thirdparty.ThirdPartyAssets;

import com.geckolib.cache.GeckoLibResources;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;

public final class RenderColossoteusFossil extends GeoEntityRenderer<EntityColossoteusFossil> {

    private static final ResourceLocation KEY = new ResourceLocation("thalassophobia", "colossoteus_fossil");
    private final RenderLiving placeholder = new RenderLiving(new ModelBiped(), 2) {

        @Override
        protected ResourceLocation getEntityTexture(Entity entity) {
            return new ResourceLocation("textures/entity/skeleton/skeleton.png");
        }

        @Override
        protected void preRenderCallback(EntityLivingBase entity, float partial) {
            org.lwjgl.opengl.GL11.glScalef(3, 3, 3);
        }
    };

    public RenderColossoteusFossil() {
        super(new GeoModel<EntityColossoteusFossil>() {

            @Override
            public ResourceLocation getModelResource(EntityColossoteusFossil mob) {
                return KEY;
            }

            @Override
            public ResourceLocation getAnimationResource(EntityColossoteusFossil mob) {
                return KEY;
            }

            @Override
            public ResourceLocation getTextureResource(EntityColossoteusFossil mob) {
                return new ResourceLocation("thalassophobia", "textures/entities/colossoteus_fossil.png");
            }
        }, 3);
    }

    @Override
    public void doRender(EntityLivingBase entity, double x, double y, double z, float yaw, float partialTicks) {
        // Keep the saved entity recoverable even when its optional original jar has been removed.
        if (ThirdPartyAssets.has("thalassophobia") && GeckoLibResources.getBakedAnimations()
            .cache()
            .containsKey(KEY)
            && GeckoLibResources.getBakedModels()
                .cache()
                .containsKey(KEY))
            super.doRender(entity, x, y, z, yaw, partialTicks);
        else {
            placeholder.setRenderManager(RenderManager.instance);
            placeholder.doRender(entity, x, y, z, yaw, partialTicks);
        }
    }
}
