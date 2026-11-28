package industries.angelic.mobrewind.common.entity;

import java.io.Reader;
import java.util.Arrays;

import net.minecraft.util.ResourceLocation;

import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ModelPose;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MolangContext;
import com.geckolib.renderer.base.GeoModelRenderer;

import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.thirdparty.ThirdPartyAssets;

/** CPU-only original-asset pose, shared by rendering and damage volumes. No client/GL or bundled original data. */
public final class ColossoteusRig {

    public static final String[] PARTS = { "head", "jaw", "body", "bone", "bone2", "bone3", "f1", "f2" };
    public static final double MAX_REACH = 40;
    private static boolean attempted;
    private static ColossoteusRig cached;
    private final BakedGeoModel model;
    private final BakedAnimations animations;

    public ColossoteusRig(Reader geometry, Reader animation) {
        GeckoLibGsonLoader loader = new GeckoLibGsonLoader();
        model = loader.loadModel(new ResourceLocation("thalassophobia", "geo/colossoteus.geo.json"), geometry);
        animations = loader.loadAnimations(animation);
    }

    /** The rig from the Thalassophobia jar, read once; null when the jar is missing. */
    public static synchronized ColossoteusRig get() {
        if (attempted) return cached;
        attempted = true;
        try (Reader geometry = ThirdPartyAssets.open("thalassophobia", "geo/colossoteus.geo.json");
            Reader animation = ThirdPartyAssets.open("thalassophobia", "animations/colossoteus.animation.json")) {
            if (geometry != null && animation != null) cached = new ColossoteusRig(geometry, animation);
        } catch (Exception failure) {
            MobRewind.LOG.error("Cannot load the Colossoteus rig from the Thalassophobia jar", failure);
        }
        return cached;
    }

    public BakedGeoModel model() {
        return model;
    }

    public BakedAnimations animations() {
        return animations;
    }

    public ModelPose pose(EntityColossoteus mob, float partial) {
        double now = mob.animationTime(partial);
        double age = Math.max(0, now - mob.getActionStart());
        double loop = now + mob.getEntityId() * 17D;
        ModelPose pose = sample(mob.getActionAnimation(), age, loop, mob.isInWater());
        if (age < 4) {
            ModelPose previous = sample(
                mob.getPreviousAction(),
                Math.max(0, now - mob.getPreviousActionStart()),
                loop,
                mob.isInWater());
            float f = (float) age / 4;
            for (String name : pose.bones()
                .keySet()) {
                BoneSnapshot to = pose.get(name)
                    .get(),
                    from = previous.get(name)
                        .get();
                to.setRotation(
                    mix(from.getRotX(), to.getRotX(), f),
                    mix(from.getRotY(), to.getRotY(), f),
                    mix(from.getRotZ(), to.getRotZ(), f));
                to.setTranslation(
                    mix(from.getTranslateX(), to.getTranslateX(), f),
                    mix(from.getTranslateY(), to.getTranslateY(), f),
                    mix(from.getTranslateZ(), to.getTranslateZ(), f));
                to.setScale(
                    mix(from.getScaleX(), to.getScaleX(), f),
                    mix(from.getScaleY(), to.getScaleY(), f),
                    mix(from.getScaleZ(), to.getScaleZ(), f));
            }
        }
        float pitch = mob.prevRotationPitch + (mob.rotationPitch - mob.prevRotationPitch) * partial;
        applyPitch(pose, pitch);
        return pose;
    }

    public static void applyPitch(ModelPose pose, float pitch) {
        // Minecraft's negative pitch is nose-up. Gecko's model-space X rotation has the opposite sign.
        pose.get("all")
            .ifPresent(root -> root.setRotation((float) -Math.toRadians(pitch), 0, root.getRotZ()));
    }

    private static float mix(float a, float b, float f) {
        return a + (b - a) * f;
    }

    public ModelPose sample(int action, double age, double loop, boolean water) {
        String clip = action == EntityColossoteus.ROAR ? "roar"
            : action == EntityColossoteus.BITE ? "attack"
                : action == EntityColossoteus.SONAR ? "attack2" : water ? "swim" : "idle";
        Animation animation = animations.getAnimation("animation.colossoteus." + clip);
        ModelPose pose = ModelPose.create(model);
        if (animation != null) {
            double length = Math.max(.001, animation.length());
            // Baked clips use seconds; entity clocks use ticks. Passing ticks aliases the tail at 20x speed.
            double time = action == 0 ? (loop / 20) % length : Math.min(age / 20, length);
            pose.apply(AnimationProcessor.evaluate(animation, time, MolangContext.EMPTY), false);
        }
        return pose;
    }

    /** Tight per-bone world-oriented AABBs, including the original cube and hierarchy transforms. */
    public double[][] bounds(ModelPose pose, float yaw) {
        double[][] bounds = new double[PARTS.length][6];
        for (double[] b : bounds) {
            Arrays.fill(b, 0, 3, Double.POSITIVE_INFINITY);
            Arrays.fill(b, 3, 6, Double.NEGATIVE_INFINITY);
        }
        double sin = Math.sin(Math.toRadians(yaw)), cos = Math.cos(Math.toRadians(yaw));
        int[] current = { -1 };
        // This is Salamander's CPU vertex emitter, not its OpenGL renderer. One traversal, no tessellator.
        GeoModelRenderer.render(model, pose, bone -> {
            current[0] = Arrays.asList(PARTS)
                .indexOf(bone.name());
            return current[0] >= 0;
        }, (x, y, z, u, v, nx, ny, nz, r, g, b, a) -> {
            double[] box = bounds[current[0]];
            double wx = -cos * x + sin * z, wz = -sin * x - cos * z;
            box[0] = Math.min(box[0], wx);
            box[3] = Math.max(box[3], wx);
            box[1] = Math.min(box[1], y + .01);
            box[4] = Math.max(box[4], y + .01);
            box[2] = Math.min(box[2], wz);
            box[5] = Math.max(box[5], wz);
        }, 1, 1, 1, 1);
        return bounds;
    }
}
