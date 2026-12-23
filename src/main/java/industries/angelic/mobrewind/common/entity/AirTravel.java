package industries.angelic.mobrewind.common.entity;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collections;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;

import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.body.BodyClearance;
import industries.angelic.behavioral.entity.body.BodyPose;
import industries.angelic.behavioral.entity.body.BodyShape;

final class AirTravel {

    private static final MethodHandle STEP = step();

    private AirTravel() {}

    // The pinned Behavioral release has BodyClearance but predates the shared flight policy.
    @SuppressWarnings("unchecked")
    private static Predicate<EntityLiving> register(BodyShape<EntityLiving> open, Class<?>... types) {
        try {
            return (Predicate<EntityLiving>) Class.forName("industries.angelic.behavioral.entity.body.WingFlight")
                .getMethod("register", BodyShape.class, Class[].class)
                .invoke(null, open, types);
        } catch (ClassNotFoundException | NoSuchMethodException older) {
            BodyClearance<EntityLiving> clearance = new BodyClearance<>(open, Collections.emptySet());
            return mob -> mob.worldObj == null || mob.worldObj.isRemote
                || mob.noClip
                || clearance.fitsAt(
                    mob,
                    new BodyPose(mob.posX, mob.posY, mob.posZ, mob.renderYawOffset, mob.rotationPitch, 0, 0));
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Cannot register wing clearance", ex);
        }
    }

    private static final Predicate<EntityLiving> LIFT = register(
        AirTravel::wings,
        EntityBaldEagle.class,
        EntityBlueJay.class,
        EntityCrow.class,
        EntityHummingbird.class,
        EntityPotoo.class,
        EntitySeagull.class,
        EntityShoebill.class,
        EntitySoulVulture.class,
        EntitySunbird.class,
        EntityToucan.class,
        EntityCrimsonMosquito.class,
        EntityTarantulaHawk.class,
        EntityWarpedMosco.class,
        EntityFly.class,
        EntityFlyingFish.class,
        EntitySugarGlider.class,
        EntityRoadrunner.class);

    static void register() {
        // Loading this class installs the wing shapes before the first flight request.
    }

    static boolean canFly(EntityLiving mob) {
        return LIFT.test(mob);
    }

    // Half-spans in blocks, measured from the rendered open wings at adult scale.
    private static double reach(EntityLiving mob) {
        if (mob instanceof EntityBaldEagle) return 1.39;
        if (mob instanceof EntityBlueJay) return 0.36;
        if (mob instanceof EntityCrow) return 0.51;
        if (mob instanceof EntityHummingbird) return 0.34;
        if (mob instanceof EntityPotoo) return 0.7;
        if (mob instanceof EntitySeagull) return 1.1;
        if (mob instanceof EntityShoebill) return 1.41;
        if (mob instanceof EntitySoulVulture) return 1.83;
        if (mob instanceof EntitySunbird) return 5.57;
        if (mob instanceof EntityToucan) return 0.73;
        if (mob instanceof EntityCrimsonMosquito mosquito) return 1.59 * mosquito.getMosquitoScale();
        if (mob instanceof EntityTarantulaHawk) return 1.66;
        if (mob instanceof EntityWarpedMosco) return 2.19;
        if (mob instanceof EntityFly) return 0.35;
        if (mob instanceof EntityFlyingFish) return 0.78;
        if (mob instanceof EntitySugarGlider) return 0.6;
        if (mob instanceof EntityRoadrunner) return 0.64;
        return 0;
    }

    private static void wings(EntityLiving mob, BodyPose pose, BodyShape.Parts out) {
        double outer = reach(mob) * (mob.isChild() ? .5 : 1);
        double inner = mob.width * .35;
        double yaw = Math.toRadians(pose.yaw), c = Math.cos(yaw), s = Math.sin(yaw);
        double depth = Math.min(outer * .42, mob.width * .55);
        int slices = Math.max(1, (int) Math.ceil((outer - inner) * 2));
        double half = (outer - inner) / (2 * slices);
        double rx = Math.abs(c) * half + Math.abs(s) * depth, rz = Math.abs(s) * half + Math.abs(c) * depth;
        for (int side = -1; side <= 1; side += 2) {
            out.none();
            for (int i = 0; i < slices; i++) {
                double x = side * (inner + half * (2 * i + 1));
                out.also(
                    c * x - rx,
                    mob.height * .32,
                    s * x - rz,
                    c * x + rx,
                    Math.max(mob.height, outer * .76),
                    s * x + rz);
            }
        }
    }

    private static MethodHandle step() {
        try {
            return MethodHandles.publicLookup()
                .findStatic(
                    FlightMotor.class,
                    "travel",
                    MethodType.methodType(void.class, EntityLivingBase.class, double.class, double.class));
        } catch (NoSuchMethodException oldVersion) {
            return null;
        } catch (IllegalAccessException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static void travel(EntityLivingBase mob, double horizontal, double vertical) {
        if (STEP == null) {
            if (mob instanceof EntitySunbird bird && !canFly(bird)) mob.motionY = Math.min(-.08, mob.motionY - .08);
            mob.moveEntity(mob.motionX, mob.motionY, mob.motionZ);
            mob.motionX *= horizontal;
            mob.motionY *= vertical;
            mob.motionZ *= horizontal;
            return;
        }
        try {
            STEP.invokeExact(mob, horizontal, vertical);
        } catch (RuntimeException | Error ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new IllegalStateException(ex);
        }
    }
}
