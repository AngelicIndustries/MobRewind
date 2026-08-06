package org.fentanylsolutions.mobrewind.api.crocodile;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;

import org.fentanylsolutions.mobrewind.common.entity.EntityGazelle;
import org.fentanylsolutions.mobrewind.common.entity.EntityRoadrunner;

/** Addon-facing registry for non-player creatures hunted by wild adult Crocodiles. */
public final class CrocodilePreyRegistry {

    private static final List<Class<? extends EntityLivingBase>> PREY_CLASSES = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        register(EntityChicken.class);
        register(EntityCow.class);
        register(EntityHorse.class);
        register(EntityOcelot.class);
        register(EntityPig.class);
        register(EntitySheep.class);
        register(EntityWolf.class);
        register(EntityVillager.class);
        register(EntityRoadrunner.class);
        register(EntityGazelle.class);
    }

    public static void register(Class<? extends EntityLivingBase> entityClass) {
        Objects.requireNonNull(entityClass, "entityClass");
        if (!PREY_CLASSES.contains(entityClass)) PREY_CLASSES.add(entityClass);
    }

    public static boolean isPrey(EntityLivingBase entity) {
        if (entity == null) return false;
        for (Class<? extends EntityLivingBase> preyClass : PREY_CLASSES) {
            if (preyClass.isInstance(entity)) return true;
        }
        return false;
    }

    public static List<Class<? extends EntityLivingBase>> getPreyClasses() {
        return java.util.Collections.unmodifiableList(PREY_CLASSES);
    }

    private CrocodilePreyRegistry() {}
}
