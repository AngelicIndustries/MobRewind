package industries.angelic.mobrewind.client.model;

import net.minecraft.util.ResourceLocation;

import com.geckolib.animation.state.ModelPose;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.model.GeoModel;

import industries.angelic.mobrewind.common.entity.ColossoteusRig;
import industries.angelic.mobrewind.common.entity.EntityColossoteus;

/**
 * Salamander only bakes models from folder and zip resource packs, not the jar Dep Ensurer serves, so the model and
 * animations come from {@link ColossoteusRig}, which reads them from the jar.
 */
public final class ModelColossoteus extends GeoModel<EntityColossoteus> {

    public static final ResourceLocation GEOMETRY = new ResourceLocation("thalassophobia", "geo/colossoteus.geo.json");
    public static final ResourceLocation ANIMATIONS = new ResourceLocation(
        "thalassophobia",
        "animations/colossoteus.animation.json");
    public static final ResourceLocation TEXTURE = new ResourceLocation(
        "thalassophobia",
        "textures/entities/colossoteus.png");

    @Override
    public ResourceLocation getModelResource(EntityColossoteus mob) {
        return GEOMETRY;
    }

    @Override
    public ResourceLocation getAnimationResource(EntityColossoteus mob) {
        return ANIMATIONS;
    }

    @Override
    public ResourceLocation getTextureResource(EntityColossoteus mob) {
        return TEXTURE;
    }

    @Override
    public BakedGeoModel getBakedModel(ResourceLocation location) {
        ColossoteusRig rig = ColossoteusRig.get();
        return rig == null ? null : rig.model();
    }

    @Override
    public BakedAnimations getBakedAnimations(EntityColossoteus mob) {
        ColossoteusRig rig = ColossoteusRig.get();
        return rig == null ? BakedAnimations.empty() : rig.animations();
    }

    @Override
    public Animation getBakedAnimation(EntityColossoteus mob, String name) {
        return getBakedAnimations(mob).getAnimation(name);
    }

    @Override
    public void setCustomAnimations(EntityColossoteus mob, long instanceId, ModelPose pose, float partialTicks) {
        ColossoteusRig rig = ColossoteusRig.get();
        if (rig != null) pose.apply(
            rig.pose(mob, partialTicks)
                .bones(),
            false);
    }
}
