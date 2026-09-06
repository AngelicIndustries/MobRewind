package org.fentanylsolutions.mobrewind.api.blobfish;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.biome.BiomeGenBase;

/** Exact addon habitats, bubble columns and sound resources; no generic-ocean or substitute-sound fallback. */
public final class BlobfishRegistry {

    public enum Sound {
        HURT,
        DEATH,
        SWIM,
        BUCKET_FILL,
        DRINK
    }

    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> BUBBLES = new CopyOnWriteArrayList<>();
    private static final String[] SOUNDS = new String[Sound.values().length];

    public static void registerHabitat(Predicate<BiomeGenBase> predicate) {
        HABITATS.add(Objects.requireNonNull(predicate));
    }

    public static void registerBubbleColumn(Predicate<EntityLivingBase> predicate) {
        BUBBLES.add(Objects.requireNonNull(predicate));
    }

    public static void registerSound(Sound kind, String resource) {
        SOUNDS[kind.ordinal()] = Objects.requireNonNull(resource);
    }

    public static String sound(Sound kind) {
        return SOUNDS[kind.ordinal()];
    }

    public static boolean isHabitat(BiomeGenBase biome) {
        if (biome == null) return false;
        if (biome == BiomeGenBase.deepOcean) return true;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(biome)) return true;
        return false;
    }

    public static boolean inBubbleColumn(EntityLivingBase entity) {
        for (Predicate<EntityLivingBase> p : BUBBLES) if (p.test(entity)) return true;
        return false;
    }

    private BlobfishRegistry() {}
}
