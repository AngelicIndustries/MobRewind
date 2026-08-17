package org.fentanylsolutions.mobrewind.api.orca;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.EntityLivingBase;

/** Addon-facing equivalents of the source Orca target and double-damage entity tags. */
public final class OrcaPreyRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(EntityLivingBase entity);
    }

    private static final List<Matcher> PREY = new CopyOnWriteArrayList<>();
    private static final List<Matcher> DOUBLE_DAMAGE_TARGETS = new CopyOnWriteArrayList<>();

    public static void registerPrey(Matcher matcher) {
        PREY.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void registerPrey(Class<? extends EntityLivingBase> entityClass) {
        registerPrey(entityClass(entityClass));
    }

    public static void registerDoubleDamageTarget(Matcher matcher) {
        DOUBLE_DAMAGE_TARGETS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void registerDoubleDamageTarget(Class<? extends EntityLivingBase> entityClass) {
        registerDoubleDamageTarget(entityClass(entityClass));
    }

    public static Matcher entityClass(Class<? extends EntityLivingBase> entityClass) {
        Objects.requireNonNull(entityClass, "entityClass");
        return entityClass::isInstance;
    }

    public static boolean isPrey(EntityLivingBase entity) {
        return matches(PREY, entity);
    }

    public static boolean takesDoubleDamage(EntityLivingBase entity) {
        return matches(DOUBLE_DAMAGE_TARGETS, entity);
    }

    private static boolean matches(List<Matcher> matchers, EntityLivingBase entity) {
        if (entity == null) return false;
        for (Matcher matcher : matchers) if (matcher.matches(entity)) return true;
        return false;
    }

    private OrcaPreyRegistry() {}
}
