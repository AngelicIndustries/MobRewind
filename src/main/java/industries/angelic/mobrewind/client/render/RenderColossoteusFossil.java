package industries.angelic.mobrewind.client.render;

import java.io.Reader;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;

import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.common.entity.EntityColossoteusFossil;
import industries.angelic.mobrewind.thirdparty.ThirdPartyAssets;

public final class RenderColossoteusFossil extends GeoEntityRenderer<EntityColossoteusFossil> {

    private static final ResourceLocation KEY = new ResourceLocation("thalassophobia", "colossoteus_fossil");
    // Read from the Thalassophobia jar once, as ModelColossoteus does: Salamander doesn't bake from Dep Ensurer's pack
    private static boolean loaded;
    private static BakedGeoModel model;
    private static BakedAnimations animations = BakedAnimations.empty();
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

            @Override
            public BakedGeoModel getBakedModel(ResourceLocation location) {
                load();
                return model;
            }

            @Override
            public BakedAnimations getBakedAnimations(EntityColossoteusFossil mob) {
                load();
                return animations;
            }

            @Override
            public Animation getBakedAnimation(EntityColossoteusFossil mob, String name) {
                return getBakedAnimations(mob).getAnimation(name);
            }
        }, 3);
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        try (Reader geometry = ThirdPartyAssets.open("thalassophobia", "geo/colossoteus_fossil.geo.json");
            Reader animation = ThirdPartyAssets
                .open("thalassophobia", "animations/colossoteus_fossil.animation.json")) {
            if (geometry == null || animation == null) return;
            GeckoLibGsonLoader loader = new GeckoLibGsonLoader();
            model = loader
                .loadModel(new ResourceLocation("thalassophobia", "geo/colossoteus_fossil.geo.json"), geometry);
            animations = loader.loadAnimations(animation);
        } catch (Exception failure) {
            model = null;
            MobRewind.LOG.error("Cannot load the Colossoteus fossil model from the Thalassophobia jar", failure);
        }
    }

    @Override
    public void doRender(EntityLivingBase entity, double x, double y, double z, float yaw, float partialTicks) {
        // Keep the saved entity recoverable even when its optional original jar has been removed.
        load();
        if (model != null) super.doRender(entity, x, y, z, yaw, partialTicks);
        else {
            placeholder.setRenderManager(RenderManager.instance);
            placeholder.doRender(entity, x, y, z, yaw, partialTicks);
        }
    }
}
