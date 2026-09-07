package org.fentanylsolutions.mobrewind.api.enderiophage;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;

/** Exact provider gates for modern blocks, habitats and gliding; no guessed replacement identities. */
public final class EnderiophageRegistry {

    public interface BlockTest {

        boolean test(World w, int x, int y, int z);
    }

    private static final List<BlockTest> RODS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> GLIDERS = new CopyOnWriteArrayList<>();
    private static final List<Recipe> RECIPES = new CopyOnWriteArrayList<>();

    public static final class Recipe {

        private final Predicate<ItemStack> input;
        private final ItemStack output;
        public final int ticks;

        public Recipe(Predicate<ItemStack> input, ItemStack output, int ticks) {
            this.input = Objects.requireNonNull(input);
            this.output = Objects.requireNonNull(output)
                .copy();
            if (output.stackSize < 1 || ticks < 1) throw new IllegalArgumentException("Invalid Capsid recipe");
            this.ticks = ticks;
        }

        public boolean matches(ItemStack s) {
            return s != null && s.stackSize > 0 && input.test(s.copy());
        }

        public ItemStack result() {
            return output.copy();
        }
    }

    public static void registerRod(BlockTest p) {
        RODS.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerGlider(Predicate<EntityLivingBase> p) {
        GLIDERS.add(Objects.requireNonNull(p));
    }

    public static void registerRecipe(Recipe p) {
        RECIPES.add(Objects.requireNonNull(p));
    }

    public static boolean rod(World w, int x, int y, int z) {
        if (!w.blockExists(x, y, z)) return false;
        for (BlockTest p : RODS) if (p.test(w, x, y, z)) return true;
        return false;
    }

    public static boolean habitat(BiomeGenBase b) {
        if (b == null) return false;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return false;
    }

    public static boolean gliding(EntityLivingBase e) {
        for (Predicate<EntityLivingBase> p : GLIDERS) if (p.test(e)) return true;
        return false;
    }

    public static Recipe recipe(ItemStack s) {
        for (Recipe p : RECIPES) if (p.matches(s)) return p;
        return null;
    }

    public static boolean permit(EnderiophageActionEvent.Kind kind, World w, Entity actor, Entity subject, int x, int y,
        int z, ItemStack offering) {
        return w != null && !w.isRemote
            && !MinecraftForge.EVENT_BUS.post(new EnderiophageActionEvent(kind, w, actor, subject, x, y, z, offering));
    }

    private EnderiophageRegistry() {}
}
