package org.fentanylsolutions.mobrewind.api.roadrunner;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

/** Addon-facing registry for creatures hunted by Roadrunners. */
public final class RoadrunnerPreyRegistry {

    private static final List<Class<? extends EntityLivingBase>> PREY_CLASSES = new CopyOnWriteArrayList<>();

    public static void register(Class<? extends EntityLivingBase> entityClass) {
        Objects.requireNonNull(entityClass, "entityClass");
        if (!PREY_CLASSES.contains(entityClass)) PREY_CLASSES.add(entityClass);
    }

    public static boolean isPrey(Entity entity) {
        if (!(entity instanceof EntityLivingBase)) return false;
        for (Class<? extends EntityLivingBase> entityClass : PREY_CLASSES) {
            if (entityClass.isInstance(entity)) return true;
        }
        return false;
    }

    public static List<Class<? extends EntityLivingBase>> getPreyClasses() {
        return Collections.unmodifiableList(PREY_CLASSES);
    }

    private RoadrunnerPreyRegistry() {}
}
