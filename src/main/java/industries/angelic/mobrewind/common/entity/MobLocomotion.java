package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.EntityLivingBase;

/** Shared modern locomotion contract. Damage is not walking; custom client travel still owns gait upkeep. */
public final class MobLocomotion {

    // Class-based and cached: safe before Forge entity registration, without loading any concrete mob from
    // an early vanilla mixin. Walking the ancestry also protects other mods' subclasses of our entities.
    private static final ClassValue<Boolean> OWNED = new ClassValue<Boolean>() {

        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> current = type; current != null; current = current.getSuperclass()) {
                if (current.getName()
                    .startsWith("industries.angelic.mobrewind.common.entity.")) return true;
            }
            return false;
        }
    };

    private MobLocomotion() {}

    /** Whether the class is one of our entities, or another mod's subclass of one. */
    public static boolean owns(Class<?> type) {
        return OWNED.get(type);
    }

    /** Applied at both vanilla hurt writes, without canceling damage, recoil, sounds, timers or status events. */
    public static float damageLimbAmount(Class<?> type, float current, float incoming) {
        return OWNED.get(type) ? current : incoming;
    }

    /** Same horizontal gait envelope as vanilla, but usable by tracker-only client travel and custom physics. */
    public static void updateHorizontalGait(EntityLivingBase mob) {
        updateHorizontalGait(mob, 4);
    }

    /** The gait with its own gain on the distance moved, as a modern {@code calculateEntityAnimation} override. */
    public static void updateHorizontalGait(EntityLivingBase mob, float gain) {
        mob.prevLimbSwingAmount = mob.limbSwingAmount;
        mob.limbSwingAmount = nextLimbAmount(
            mob.limbSwingAmount,
            mob.posX - mob.prevPosX,
            mob.posZ - mob.prevPosZ,
            gain);
        mob.limbSwing += mob.limbSwingAmount;
    }

    /** Vanilla's gait step, just taken, taken again on the mob's own measure. */
    public static void redoGait(EntityLivingBase mob, ModernGait gait) {
        mob.limbSwing -= mob.limbSwingAmount;
        float target = Math
            .min(1, gait.gaitTarget(mob.posX - mob.prevPosX, mob.posY - mob.prevPosY, mob.posZ - mob.prevPosZ));
        mob.limbSwingAmount = mob.prevLimbSwingAmount + (target - mob.prevLimbSwingAmount) * .4F;
        mob.limbSwing += mob.limbSwingAmount;
    }

    public static float nextLimbAmount(float current, double dx, double dz) {
        return nextLimbAmount(current, dx, dz, 4);
    }

    public static float nextLimbAmount(float current, double dx, double dz, float gain) {
        float target = (float) Math.min(1, Math.sqrt(dx * dx + dz * dz) * gain);
        return current + (target - current) * .4F;
    }
}
