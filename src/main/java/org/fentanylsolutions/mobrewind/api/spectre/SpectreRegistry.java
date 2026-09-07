package org.fentanylsolutions.mobrewind.api.spectre;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Exact optional hand, damage-tag and outer-End habitat providers; no whole-central-End substitution. */
public final class SpectreRegistry {

    private static final List<Predicate<EntityPlayer>> HEARTS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<DamageSource>> BYPASS = new CopyOnWriteArrayList<>();

    public static void registerHeartHolder(Predicate<EntityPlayer> p) {
        HEARTS.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerBypassDamage(Predicate<DamageSource> p) {
        BYPASS.add(Objects.requireNonNull(p));
    }

    private static <T> boolean any(List<Predicate<T>> list, T value) {
        for (Predicate<T> p : list) if (p.test(value)) return true;
        return false;
    }

    public static boolean holdsHeart(EntityPlayer p) {
        ItemStack s = p.getHeldItem();
        return s != null && s.stackSize > 0 && s.getItem() == ModItems.SOUL_HEART || any(HEARTS, p);
    }

    public static boolean isHabitat(BiomeGenBase b) {
        return b != null && (any(HABITATS, b)
            || b != BiomeGenBase.sky && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END));
    }

    public static boolean permitsDamage(DamageSource s) {
        return s != null && ("magic".equals(s.getDamageType()) || s == DamageSource.outOfWorld
            || s.canHarmInCreative()
            || s.getEntity() instanceof EntityPlayer && ((EntityPlayer) s.getEntity()).capabilities.isCreativeMode
            || any(BYPASS, s));
    }

    private SpectreRegistry() {}
}
