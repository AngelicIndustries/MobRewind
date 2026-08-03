package org.fentanylsolutions.mobrewind.api.grizzly;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityWolf;

/** Addon-facing registry for animals hunted by untamed Grizzly Bears. */
public final class GrizzlyBearPreyRegistry {

    private static final List<Class<? extends EntityLivingBase>> PREY_CLASSES = new CopyOnWriteArrayList<>();

    static {
        register(EntityWolf.class);
    }

    public static void register(Class<? extends EntityLivingBase> entityClass) {
        Objects.requireNonNull(entityClass, "entityClass");
        if (!PREY_CLASSES.contains(entityClass)) PREY_CLASSES.add(entityClass);
    }

    public static List<Class<? extends EntityLivingBase>> getPreyClasses() {
        return java.util.Collections.unmodifiableList(PREY_CLASSES);
    }

    private GrizzlyBearPreyRegistry() {}
}
