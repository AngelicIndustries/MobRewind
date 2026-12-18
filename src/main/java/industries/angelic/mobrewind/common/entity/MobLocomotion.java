package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

/** Shared modern locomotion contract. Damage is not walking; custom client travel still owns gait upkeep. */
public final class MobLocomotion {

    // Class-based and cached: safe before Forge entity registration, without loading any concrete mob from
    // an early vanilla mixin. Walking the ancestry also protects other mods' subclasses of our entities.
    private static final ClassValue<Boolean> OWNED = new ClassValue<Boolean>() {

        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> current = type; current != null; current = current.getSuperclass()) {
                String name = current.getName();
                if (name.startsWith("industries.angelic.mobrewind.common.entity.")
                    || name.startsWith("industries.angelic.mobrewindseamonsters.common.entity.")) return true;
            }
            return false;
        }
    };

    private MobLocomotion() {}

    /** Modern players sit 0.35 blocks below the seat. Legacy getYOffset subtracts 0.5 from the player origin. */
    static double riderOffset(Entity rider) {
        return rider instanceof EntityPlayer ? rider.yOffset - .35 : rider.getYOffset();
    }

    /** Mosquitoes and enderiophages ride a quarter of the way from the host's feet to its eyes. */
    static double attachmentY(EntityLivingBase host) {
        // Neither posY nor getEyeHeight() alone uses the same origin on local and remote 1.7 players.
        if (host instanceof EntityPlayer) return host.boundingBox.minY + 1.62 * .25;
        return host.posY + Math.max(0, host.getEyeHeight() * .25F);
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

    /** In water, tracker interpolation already moved this client. Leave dry travel to resolve ground contact. */
    static boolean trackSwimming(EntityLivingBase mob) {
        if (!mob.worldObj.isRemote || !mob.isInWater()) return false;
        updateSwimGait(mob);
        return true;
    }

    /** Custom swimming skips the gait step at the end of vanilla travel. */
    static void updateSwimGait(EntityLivingBase mob) {
        if (mob instanceof ModernGait) {
            mob.prevLimbSwingAmount = mob.limbSwingAmount;
            applyGait(mob, (ModernGait) mob);
        } else updateHorizontalGait(mob);
    }

    /** Vanilla's gait step, just taken, taken again on the mob's own measure. */
    public static void redoGait(EntityLivingBase mob, ModernGait gait) {
        mob.limbSwing -= mob.limbSwingAmount;
        applyGait(mob, gait);
    }

    private static void applyGait(EntityLivingBase mob, ModernGait gait) {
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
