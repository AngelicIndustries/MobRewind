package org.fentanylsolutions.mobrewind.api.hammerhead;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

/** Exact missing-modern-creature hooks; an unrelated water mob is never treated as a schooling fish. */
public final class HammerheadRegistry {

    private static final List<Predicate<EntityLivingBase>> FISH = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> GUARDIANS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();

    public static void registerSchoolingFish(Predicate<EntityLivingBase> p) {
        FISH.add(Objects.requireNonNull(p));
    }

    public static void registerGuardian(Predicate<EntityLivingBase> p) {
        GUARDIANS.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static boolean isSchoolingFish(EntityLivingBase e) {
        for (Predicate<EntityLivingBase> p : FISH) if (p.test(e)) return true;
        return false;
    }

    public static boolean isGuardian(EntityLivingBase e) {
        for (Predicate<EntityLivingBase> p : GUARDIANS) if (p.test(e)) return true;
        return false;
    }

    public static boolean isMimicOctopus(EntityLivingBase e) {
        return "mobrewind.mimic_octopus".equals(EntityList.getEntityString(e));
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        if (BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.OCEAN)
            && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.HOT)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END)) return true;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return false;
    }

    private HammerheadRegistry() {}

    /** Modern recipe is tooth + wooden rod + kelp -> six, not the vanilla feather arrow recipe. */
    public static void registerKelpIngredient(net.minecraft.item.ItemStack kelp) {
        Objects.requireNonNull(kelp);
        net.minecraftforge.oredict.ShapedOreRecipe recipe = new net.minecraftforge.oredict.ShapedOreRecipe(
            new net.minecraft.item.ItemStack(org.fentanylsolutions.mobrewind.common.item.ModItems.SHARK_TOOTH_ARROW, 6),
            "T",
            "S",
            "K",
            'T',
            org.fentanylsolutions.mobrewind.common.item.ModItems.SHARK_TOOTH,
            'S',
            "stickWood",
            'K',
            kelp.copy());
        cpw.mods.fml.common.registry.GameRegistry.addRecipe(recipe);
    }
}
