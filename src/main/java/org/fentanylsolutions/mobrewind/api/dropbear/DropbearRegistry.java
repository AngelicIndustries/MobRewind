package org.fentanylsolutions.mobrewind.api.dropbear;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.biome.BiomeGenBase;

/** Exact optional modern Nether habitat/villager providers, without broad Nether replacements. */
public final class DropbearRegistry {

    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> EXCLUSIONS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> VILLAGERS = new CopyOnWriteArrayList<>();

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerNoDefaultMonsters(Predicate<BiomeGenBase> p) {
        EXCLUSIONS.add(Objects.requireNonNull(p));
    }

    public static void registerVillager(Predicate<EntityLivingBase> p) {
        VILLAGERS.add(Objects.requireNonNull(p));
    }

    public static boolean habitat(BiomeGenBase b) {
        if (b == null) return false;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        for (Predicate<BiomeGenBase> p : EXCLUSIONS) if (p.test(b)) return false;
        return b == BiomeGenBase.hell;
    }

    public static boolean prey(EntityLivingBase e) {
        if (e == null || !e.isEntityAlive()) return false;
        if (e instanceof EntityPlayer) return !((EntityPlayer) e).capabilities.disableDamage;
        if (e instanceof EntityVillager) return true;
        for (Predicate<EntityLivingBase> p : VILLAGERS) if (p.test(e)) return true;
        return false;
    }

    private DropbearRegistry() {}
}
