package org.fentanylsolutions.mobrewind.api.fly;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityZombie;

/** Addon-facing targets that Flies may harmlessly annoy down to two health. */
public final class FlyTargetRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(EntityLivingBase entity);
    }

    private static final List<Matcher> TARGETS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        register(entity -> entity instanceof EntityZombie && !(entity instanceof EntityPigZombie));
    }

    public static void register(Matcher matcher) {
        TARGETS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static Matcher entityClass(Class<? extends EntityLivingBase> entityClass) {
        Objects.requireNonNull(entityClass, "entityClass");
        return entityClass::isInstance;
    }

    public static boolean isTarget(EntityLivingBase entity) {
        if (entity == null) return false;
        for (Matcher matcher : TARGETS) {
            if (matcher.matches(entity)) return true;
        }
        return false;
    }

    private FlyTargetRegistry() {}
}
