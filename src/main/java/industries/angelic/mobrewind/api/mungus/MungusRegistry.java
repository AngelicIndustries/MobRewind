package industries.angelic.mobrewind.api.mungus;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import industries.angelic.mobrewind.common.entity.EntityMungus;

/** Exact carried block+metadata identities, with independent optional biome and future defender providers. */
public final class MungusRegistry {

    public interface Surface {

        boolean matches(World world, int x, int y, int z, boolean nether);
    }

    private static final List<Surface> SURFACES = new CopyOnWriteArrayList<>();

    public static void registerSurface(Surface surface) {
        SURFACES.add(Objects.requireNonNull(surface));
    }

    public static boolean replaceable(World world, int x, int y, int z, boolean nether) {
        Block b = world.getBlock(x, y, z);
        if (nether ? b == Blocks.netherrack : b == Blocks.grass || b == Blocks.dirt || b == Blocks.mycelium)
            return true;
        for (Surface surface : SURFACES) if (surface.matches(world, x, y, z, nether)) return true;
        return false;
    }

    public static final class Mushroom {

        public final Block block, ground;
        public final int metadata, groundMetadata;
        public final boolean warped, nether;
        private volatile Supplier<BiomeGenBase> biome;
        private final Predicate<ItemStack> item;

        public Mushroom(Block block, int metadata, Block ground, int groundMetadata, Supplier<BiomeGenBase> biome,
            boolean warped, boolean nether, Predicate<ItemStack> item) {
            this.block = Objects.requireNonNull(block);
            this.metadata = metadata;
            this.ground = Objects.requireNonNull(ground);
            this.groundMetadata = groundMetadata;
            this.biome = Objects.requireNonNull(biome);
            this.warped = warped;
            this.nether = nether;
            this.item = Objects.requireNonNull(item);
        }

        public BiomeGenBase biome() {
            return biome.get();
        }

        public boolean matches(World world, int x, int y, int z) {
            return world.getBlock(x, y, z) == block && world.getBlockMetadata(x, y, z) == metadata;
        }

        public boolean same(Mushroom other) {
            return other != null && other.block == block && other.metadata == metadata;
        }
    }

    private static final List<Mushroom> MUSHROOMS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<BiConsumer<EntityMungus, EntityLivingBase>> DEFENDERS = new CopyOnWriteArrayList<>();

    public static void register(Mushroom mushroom) {
        MUSHROOMS.add(Objects.requireNonNull(mushroom));
    }

    public static void unregister(Mushroom mushroom) {
        MUSHROOMS.remove(mushroom);
    }

    /** Attach an exact biome provider independently of the carried mushroom's block provider. */
    public static void registerBiome(Block block, int metadata, Supplier<BiomeGenBase> biome) {
        Mushroom m = fromBlock(block, metadata);
        if (m == null) throw new IllegalArgumentException("Register the exact mushroom first");
        m.biome = Objects.requireNonNull(biome);
    }

    public static void registerBreedable(Predicate<ItemStack> predicate) {
        FOOD.add(Objects.requireNonNull(predicate));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> predicate) {
        HABITATS.add(Objects.requireNonNull(predicate));
    }

    public static void registerDefender(BiConsumer<EntityMungus, EntityLivingBase> defender) {
        DEFENDERS.add(Objects.requireNonNull(defender));
    }

    public static void alert(EntityMungus mob, EntityLivingBase attacker) {
        for (BiConsumer<EntityMungus, EntityLivingBase> defender : DEFENDERS) defender.accept(mob, attacker);
    }

    public static Mushroom fromItem(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return null;
        for (Mushroom m : MUSHROOMS) if (m.item.test(stack)) return m;
        return null;
    }

    public static Mushroom fromBlock(Block block, int metadata) {
        for (Mushroom m : MUSHROOMS) if (m.block == block && m.metadata == metadata) return m;
        return null;
    }

    public static boolean breedable(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return false;
        for (Predicate<ItemStack> p : FOOD) if (p.test(stack)) return true;
        return false;
    }

    public static boolean habitat(BiomeGenBase biome) {
        if (biome == null) return false;
        if (biome == BiomeGenBase.mushroomIsland || biome == BiomeGenBase.mushroomIslandShore
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.MUSHROOM)
            || "Fungal Fen".equalsIgnoreCase(biome.biomeName)) return true;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(biome)) return true;
        return false;
    }

    public static void registerDefaults() {
        for (Block block : new Block[] { Blocks.red_mushroom, Blocks.brown_mushroom }) register(
            new Mushroom(
                block,
                0,
                Blocks.mycelium,
                0,
                () -> BiomeGenBase.mushroomIsland,
                false,
                false,
                s -> s.getItem() == Item.getItemFromBlock(block) && s.getItemDamage() == 0));
    }

    private MungusRegistry() {}
}
