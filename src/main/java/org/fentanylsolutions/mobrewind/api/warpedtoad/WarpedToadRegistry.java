package org.fentanylsolutions.mobrewind.api.warpedtoad;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySilverfish;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;

import org.fentanylsolutions.mobrewind.common.entity.EntityCrimsonMosquito;
import org.fentanylsolutions.mobrewind.common.entity.EntityFly;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Additive exact-food/prey/habitat hooks; absent modern habitats are not mapped to generic Nether. */
public final class WarpedToadRegistry {

    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>(),
        TAME = new CopyOnWriteArrayList<>(), BREED = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> PREY = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static Item shroomlight;

    public static void registerFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerTamingFood(Predicate<ItemStack> p) {
        TAME.add(Objects.requireNonNull(p));
    }

    public static void registerBreedingFood(Predicate<ItemStack> p) {
        BREED.add(Objects.requireNonNull(p));
    }

    public static void registerPrey(Predicate<EntityLivingBase> p) {
        PREY.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerShroomlight(Item item) {
        shroomlight = Objects.requireNonNull(item);
    }

    public static Item getShroomlight() {
        return shroomlight;
    }

    private static boolean matches(ItemStack s, List<Predicate<ItemStack>> list) {
        for (Predicate<ItemStack> p : list) if (p.test(s)) return true;
        return false;
    }

    public static boolean isTamingFood(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == ModItems.MOSQUITO_LARVA || matches(s, TAME));
    }

    public static boolean isBreedingFood(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == ModItems.MOSQUITO_LARVA || matches(s, BREED));
    }

    public static boolean isFood(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() == ModItems.MAGGOT || s.getItem() == ModItems.MOSQUITO_LARVA || matches(s, FOOD));
    }

    public static boolean isPrey(EntityLivingBase e) {
        if (e instanceof EntitySpider || e instanceof EntitySilverfish
            || e instanceof EntityFly
            || e instanceof EntityCrimsonMosquito) return true;
        String name = EntityList.getEntityString(e);
        if ("mobrewind.cockroach".equals(name) || "mobrewind.warped_mosco".equals(name)
            || "mobrewind.leafcutter_ant".equals(name)
            || "mobrewind.tarantula_hawk".equals(name)) return true;
        for (Predicate<EntityLivingBase> p : PREY) if (p.test(e)) return true;
        return false;
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        String n = b.biomeName.toLowerCase(Locale.ROOT)
            .replace('_', ' ');
        if (n.equals("warped forest") || n.equals("crimson gardens")
            || n.equals("warped desert")
            || n.equals("inverted forest")
            || n.equals("quartz flats")) return true;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return false;
    }

    private WarpedToadRegistry() {}
}
