package org.fentanylsolutions.mobrewind.api.sunbird;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;

/** Addon-facing equivalent of Alex's Mobs' {@code sunbird_scorch_targets} entity tag. */
public final class SunbirdScorchTargetRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(EntityLivingBase entity);
    }

    private static final List<Matcher> TARGETS = new CopyOnWriteArrayList<>();
    private static final List<Matcher> CURSE_TARGETS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        // Vanilla 1.7 encodes ordinary and villager Zombies in one class. The modern tag contains only the ordinary
        // Zombie type, while Skeleton covers both ordinary and Wither Skeleton variants.
        register(entity -> entity.getClass() == EntityZombie.class && !((EntityZombie) entity).isVillager());
        register(entityClass(EntitySkeleton.class));
        register(entityClass(EntityWither.class));
    }

    public static void register(Matcher matcher) {
        TARGETS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    /**
     * Registers a target that also receives Sunbird's Curse for 200 ticks on every scorch pulse. This is the source
     * Phantom behavior and lets addons preserve it for 1.7.10 Phantom backports without a hard dependency.
     */
    public static void registerCurseTarget(Matcher matcher) {
        Matcher checked = Objects.requireNonNull(matcher, "matcher");
        TARGETS.add(checked);
        CURSE_TARGETS.add(checked);
    }

    public static Matcher entityClass(Class<? extends EntityLivingBase> entityClass) {
        Objects.requireNonNull(entityClass, "entityClass");
        return entityClass::isInstance;
    }

    public static boolean isTarget(EntityLivingBase entity) {
        if (entity == null || !entity.isEntityAlive()) return false;
        for (Matcher matcher : TARGETS) if (matcher.matches(entity)) return true;
        return false;
    }

    public static boolean receivesCurse(EntityLivingBase entity) {
        if (entity == null || !entity.isEntityAlive()) return false;
        for (Matcher matcher : CURSE_TARGETS) if (matcher.matches(entity)) return true;
        return false;
    }

    private SunbirdScorchTargetRegistry() {}
}
