package org.fentanylsolutions.mobrewind.api.mimicube;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;

import org.fentanylsolutions.mobrewind.common.entity.EntityMimicube;

/** Exact-provider bridges. No generic held-item shield, spare-hotbar offhand, or central-End substitution. */
public final class MimicubeRegistry {

    public interface RangedWeapon {

        boolean matches(ItemStack stack);

        /** Crossbows in the source use a separate 20-goal-update cooldown and no draw. */
        default boolean isCrossbow() {
            return false;
        }

        void shoot(EntityMimicube shooter, EntityLivingBase target, float power);
    }

    private static final List<Function<EntityLivingBase, ItemStack>> OFFHANDS = new ArrayList<>();
    private static final List<Predicate<ItemStack>> SHIELDS = new ArrayList<>();
    private static final List<RangedWeapon> WEAPONS = new ArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new ArrayList<>();
    private static final List<Consumer<ItemStack>> COPY_SANITIZERS = new ArrayList<>();
    private static final Set<Integer> MENDING = new HashSet<>();
    private static final RangedWeapon BOW = new RangedWeapon() {

        public boolean matches(ItemStack s) {
            return s != null && s.getItem() instanceof ItemBow;
        }

        public void shoot(EntityMimicube s, EntityLivingBase target, float power) {
            s.shootArrow(target, power);
        }
    };

    public static void registerOffhand(Function<EntityLivingBase, ItemStack> getter) {
        OFFHANDS.add(getter);
    }

    public static ItemStack offhand(EntityLivingBase entity) {
        if (entity instanceof EntityMimicube) return ((EntityMimicube) entity).getOffhandItem();
        for (Function<EntityLivingBase, ItemStack> getter : OFFHANDS) {
            ItemStack s = getter.apply(entity);
            if (s != null && s.stackSize > 0) return s;
        }
        return null;
    }

    public static void registerShield(Predicate<ItemStack> matcher) {
        SHIELDS.add(matcher);
    }

    public static boolean isShield(ItemStack s) {
        if (s != null && s.stackSize > 0) for (Predicate<ItemStack> p : SHIELDS) if (p.test(s)) return true;
        return false;
    }

    public static void registerRangedWeapon(RangedWeapon weapon) {
        WEAPONS.add(weapon);
    }

    public static RangedWeapon weapon(ItemStack s) {
        if (s == null || s.stackSize <= 0) return null;
        for (RangedWeapon w : WEAPONS) if (w.matches(s)) return w;
        return BOW.matches(s) ? BOW : null;
    }

    /** Outer-End habitat providers only; central vanilla Sky is explicitly excluded. */
    public static void registerHabitat(Predicate<BiomeGenBase> matcher) {
        HABITATS.add(matcher);
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null || b == BiomeGenBase.sky) return false;
        if (net.minecraftforge.common.BiomeDictionary
            .isBiomeOfType(b, net.minecraftforge.common.BiomeDictionary.Type.END)) return true;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return false;
    }

    public static void registerMending(int id) {
        if (id >= 0) MENDING.add(id);
    }

    public static boolean isMending(int id) {
        return MENDING.contains(id);
    }

    /** Inventory-bearing tools can strip copied contents without changing the original. */
    public static void registerCopySanitizer(Consumer<ItemStack> sanitizer) {
        COPY_SANITIZERS.add(sanitizer);
    }

    public static void sanitizeCopy(ItemStack s) {
        for (Consumer<ItemStack> c : COPY_SANITIZERS) c.accept(s);
    }

    private MimicubeRegistry() {}
}
