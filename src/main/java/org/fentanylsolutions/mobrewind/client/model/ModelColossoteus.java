package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.common.entity.ColossoteusRig;
import org.fentanylsolutions.mobrewind.common.entity.EntityColossoteus;

import com.geckolib.animation.state.ModelPose;
import com.geckolib.model.GeoModel;

public final class ModelColossoteus extends GeoModel<EntityColossoteus> {

    public static final ResourceLocation KEY = new ResourceLocation("thalassophobia", "colossoteus");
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
    public void setCustomAnimations(EntityColossoteus mob, long instanceId, ModelPose pose, float partialTicks) {
        ColossoteusRig rig = ColossoteusRig.get();
        if (rig != null) pose.apply(
            rig.pose(mob, partialTicks)
                .bones(),
            false);
    }
}
