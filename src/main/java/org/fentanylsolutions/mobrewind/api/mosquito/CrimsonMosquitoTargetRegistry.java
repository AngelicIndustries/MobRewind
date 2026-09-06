package org.fentanylsolutions.mobrewind.api.mosquito;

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
import org.fentanylsolutions.mobrewind.common.entity.EntityGorilla;
import org.fentanylsolutions.mobrewind.common.entity.EntityGrizzlyBear;
import org.fentanylsolutions.mobrewind.common.entity.EntityRoadrunner;

/** Addon-facing equivalent of Alex's Mobs' {@code crimson_mosquito_targets} entity tag. */
public final class CrimsonMosquitoTargetRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(EntityLivingBase entity);
    }

    private static final List<Matcher> TARGETS = new CopyOnWriteArrayList<>();
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        register(EntityChicken.class);
        register(EntityCow.class);
        register(EntityHorse.class);
        register(EntityOcelot.class);
        register(EntityPig.class);
        register(EntitySheep.class);
        register(EntityVillager.class);
        register(EntityWolf.class);
        register(EntityRoadrunner.class);
        register(EntityGazelle.class);
        register(EntityGrizzlyBear.class);
        register(EntityGorilla.class);
    }

    public static void register(Matcher matcher) {
        TARGETS.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static void register(Class<? extends EntityLivingBase> entityClass) {
        register(entityClass(entityClass));
    }

    public static Matcher entityClass(Class<? extends EntityLivingBase> entityClass) {
        Objects.requireNonNull(entityClass, "entityClass");
        return entityClass::isInstance;
    }

    public static boolean isTarget(EntityLivingBase entity) {
        if (entity == null) return false;
        for (Matcher matcher : TARGETS) if (matcher.matches(entity)) return true;
        return false;
    }

    private CrimsonMosquitoTargetRegistry() {}
}
