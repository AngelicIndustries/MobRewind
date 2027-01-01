package industries.angelic.mobrewind.gametest;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;

import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.entity.EntityAlligatorSnappingTurtle;
import industries.angelic.mobrewind.common.entity.EntityAnaconda;
import industries.angelic.mobrewind.common.entity.EntityBaldEagle;
import industries.angelic.mobrewind.common.entity.EntityBlobfish;
import industries.angelic.mobrewind.common.entity.EntityCachalotWhale;
import industries.angelic.mobrewind.common.entity.EntityCatfish;
import industries.angelic.mobrewind.common.entity.EntityCaveCentipede;
import industries.angelic.mobrewind.common.entity.EntityCockroach;
import industries.angelic.mobrewind.common.entity.EntityCrocodile;
import industries.angelic.mobrewind.common.entity.EntityDevilsHolePupfish;
import industries.angelic.mobrewind.common.entity.EntityEnderiophage;
import industries.angelic.mobrewind.common.entity.EntityFlutter;
import industries.angelic.mobrewind.common.entity.EntityFly;
import industries.angelic.mobrewind.common.entity.EntityGuster;
import industries.angelic.mobrewind.common.entity.EntityHammerheadShark;
import industries.angelic.mobrewind.common.entity.EntityMantisShrimp;
import industries.angelic.mobrewind.common.entity.EntityMimicOctopus;
import industries.angelic.mobrewind.common.entity.EntityMudskipper;
import industries.angelic.mobrewind.common.entity.EntityMungus;
import industries.angelic.mobrewind.common.entity.EntityMurmur;
import industries.angelic.mobrewind.common.entity.EntityOrca;
import industries.angelic.mobrewind.common.entity.EntityPlatypus;
import industries.angelic.mobrewind.common.entity.EntityRockyRoller;
import industries.angelic.mobrewind.common.entity.EntitySeal;
import industries.angelic.mobrewind.common.entity.EntitySkreecher;
import industries.angelic.mobrewind.common.entity.EntitySpectre;
import industries.angelic.mobrewind.common.entity.EntityTarantulaHawk;
import industries.angelic.mobrewind.common.entity.EntityToucan;
import industries.angelic.mobrewind.common.entity.EntityUnderminer;
import industries.angelic.mobrewind.common.entity.PupfishChunk;
import industries.angelic.mobrewind.config.MobConfig;

public final class MobRewindSpawnTerrainGameTests {

    private MobRewindSpawnTerrainGameTests() {}

    private static final WorldType TALL = new WorldType("mrtest") {

        @Override
        public double getHorizon(World world) {
            return 190;
        }
    };

    private static final class Column implements AutoCloseable {

        final Runnable restore;

        final TestContext t;
        final World w;
        final int x, z, sea;
        final byte[] biomes;
        final int index;

        Column(TestContext t, int sea) {
            this.t = t;
            this.sea = sea;
            w = t.world();
            x = MathHelper.floor_double(t.x(0));
            z = MathHelper.floor_double(t.z(0));
            biomes = w.getChunkFromBlockCoords(x, z)
                .getBiomeArray();
            index = (x & 15) + 16 * (z & 15);
            byte old = biomes[index];
            WorldType type = w.getWorldInfo()
                .getTerrainType();
            int light = w.skylightSubtracted;
            restore = () -> {
                biomes[index] = old;
                w.getWorldInfo()
                    .setTerrainType(type);
                w.skylightSubtracted = light;
                fill(sea - 54, sea + 32, Blocks.air);
                w.setBlockToAir(x + 2, sea - 8, z);
                w.setBlockToAir(x + 1, sea - 1, z);
            };
            w.getWorldInfo()
                .setTerrainType(sea == 63 ? WorldType.DEFAULT : TALL);
            t.check(SpawnTerrain.seaLevel(w) == sea, "wrong provider horizon");
            w.skylightSubtracted = 0;
            biome(BiomeGenBase.plains);
        }

        @Override
        public void close() {
            restore.run();
        }

        void biome(BiomeGenBase b) {
            biomes[index] = (byte) b.biomeID;
        }

        void fill(int bottom, int top, Block block) {
            for (int y = bottom; y <= top; y++) w.setBlock(x, y, z, block, 0, 2);
        }

        void check(EntityLiving mob, int y, boolean expected) {
            mob.setPosition(x + .5, y, z + .5);
            mob.getRNG()
                .setSeed(17);
            boolean allowed = false;
            for (int i = 0; i < 64 && !allowed; i++) allowed = mob.getCanSpawnHere();
            t.check(
                allowed == expected,
                mob.getClass()
                    .getSimpleName() + " at "
                    + y
                    + " with surface "
                    + sea
                    + " expected "
                    + expected);
        }

        void cave(EntityLiving mob, int depth) {
            int y = sea - depth;
            fill(y + 4, sea - 1, Blocks.stone);
            w.setBlock(x, y, z, Blocks.stone);
            check(mob, y + 1, false);
            w.setBlockToAir(x, y, z);
            w.setBlock(x, y - 1, z, Blocks.stone);
            check(mob, y, true);
            fill(y - 1, sea - 1, Blocks.air);
        }
    }

    @GameTest(description = "cave depth follows nearby ground and ignores distant islands")
    public static void caveDepth(TestContext t) {
        for (int sea : new int[] { 63, 190 }) try (Column c = new Column(t, sea)) {
            c.w.skylightSubtracted = 15;
            c.cave(new EntityRockyRoller(c.w), 14);
            c.cave(new EntitySkreecher(c.w), 44);
            c.cave(new EntityCaveCentipede(c.w), 48);
            c.cave(new EntityMurmur(c.w), 51);
            c.fill(sea + 24, sea + 32, Blocks.stone);
            c.check(new EntityRockyRoller(c.w), sea - 14, false);
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "pack depth settings measure blocks below ground or water")
    public static void customDepth(TestContext t) {
        int centipede = MobConfig.caveCentipedeMinimumDepth, murmur = MobConfig.murmurMinimumDepth,
            blob = MobConfig.blobfishMinimumDepth;
        t.onEnd(() -> {
            MobConfig.caveCentipedeMinimumDepth = centipede;
            MobConfig.murmurMinimumDepth = murmur;
            MobConfig.blobfishMinimumDepth = blob;
        });
        MobConfig.caveCentipedeMinimumDepth = 20;
        MobConfig.murmurMinimumDepth = 26;
        MobConfig.blobfishMinimumDepth = 8;
        for (int sea : new int[] { 63, 190 }) try (Column c = new Column(t, sea)) {
            c.w.skylightSubtracted = 15;
            c.cave(new EntityCaveCentipede(c.w), 20);
            c.cave(new EntityMurmur(c.w), 26);
            c.fill(sea - 10, sea - 1, Blocks.water);
            c.check(new EntityBlobfish(c.w), sea - 8, true);
            c.check(new EntityBlobfish(c.w), sea - 7, false);
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "mineshafts, dark floors and moss need a local roof")
    public static void caveCover(TestContext t) {
        for (int sea : new int[] { 63, 190 }) try (Column c = new Column(t, sea)) {
            c.w.skylightSubtracted = 15;
            int y = sea - 8;
            c.w.setBlock(c.x, y - 1, c.z, Blocks.stone);
            c.w.setBlock(c.x + 2, y, c.z, Blocks.fence);
            EntityUnderminer miner = new EntityUnderminer(c.w);
            EntityCockroach roach = new EntityCockroach(c.w);
            EntityFlutter flutter = new EntityFlutter(c.w);
            c.check(miner, y, false);
            c.check(roach, y, false);
            c.fill(y + 4, sea - 1, Blocks.stone);
            c.check(miner, y, true);
            c.check(roach, y, true);
            c.check(flutter, y, false);
            c.w.setBlock(c.x, y - 1, c.z, Blocks.mossy_cobblestone);
            c.check(flutter, y, true);
            c.w.setBlock(c.x, y - 1, c.z, Blocks.stonebrick, 1, 2);
            c.check(flutter, y, true);
            c.w.setBlock(c.x, y - 1, c.z, Blocks.stonebrick, 0, 2);
            c.check(flutter, y, false);
            Block moss = GameRegistry.findBlock("etfuturum", "moss_block");
            if (ganymedes01.etfuturum.configuration.configs.ConfigExperiments.enableMossAzalea) {
                t.check(moss != null, "missing Et Futurum moss");
                c.w.setBlock(c.x, y - 1, c.z, moss);
                c.check(flutter, y, true);
                c.fill(y + 4, sea - 1, Blocks.air);
                c.check(flutter, y, false);
            }
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "sharks and orcas take the top 17 water blocks, blobfish the depths")
    public static void waterDepth(TestContext t) {
        for (int sea : new int[] { 63, 190 }) try (Column c = new Column(t, sea)) {
            c.fill(sea - 40, sea - 1, Blocks.water);
            for (EntityLiving fish : new EntityLiving[] { new EntityHammerheadShark(c.w), new EntityOrca(c.w) }) {
                c.check(fish, sea, false);
                c.check(fish, sea - 1, true);
                c.check(fish, sea - 17, true);
                c.check(fish, sea - 18, false);
            }
            EntityBlobfish blob = new EntityBlobfish(c.w);
            c.check(blob, sea - 29, true);
            c.check(blob, sea - 28, false);
            c.w.setBlockToAir(c.x, sea - 20, c.z);
            c.check(blob, sea - 29, false);
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "shrimp and octopuses check the floor, whales need open sea")
    public static void ocean(TestContext t) {
        for (int sea : new int[] { 63, 190 }) try (Column c = new Column(t, sea)) {
            c.biome(BiomeGenBase.ocean);
            Block mud = GameRegistry.findBlock("etfuturum", "mud");
            t.check(mud != null, "missing Et Futurum mud");
            c.w.setBlock(c.x, sea - 12, c.z, mud);
            c.fill(sea - 11, sea - 1, Blocks.water);
            EntityMantisShrimp shrimp = new EntityMantisShrimp(c.w);
            c.check(shrimp, sea - 5, true);
            c.w.setBlock(c.x, sea - 12, c.z, Blocks.stone);
            c.check(shrimp, sea - 5, false);
            EntityMimicOctopus mimic = new EntityMimicOctopus(c.w);
            c.check(mimic, sea - 5, true);
            EntityCachalotWhale whale = new EntityCachalotWhale(c.w);
            c.check(whale, sea - 5, true);
            c.w.setBlock(c.x, sea + 3, c.z, Blocks.stone);
            c.check(whale, sea - 5, false);
            c.fill(sea, sea + 13, Blocks.water);
            c.check(whale, sea - 5, true);
            c.w.setBlock(c.x, sea + 14, c.z, Blocks.water);
            c.check(whale, sea - 5, false);
            c.w.setBlock(c.x, sea + 1, c.z, Blocks.stone);
            c.check(mimic, sea + 2, false);
            c.w.setBlock(c.x, sea + 1, c.z, mud);
            c.check(shrimp, sea + 2, false);
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "river banks, daylight and the world ceiling move with the world")
    public static void banks(TestContext t) {
        for (int sea : new int[] { 63, 190 }) try (Column c = new Column(t, sea)) {
            for (EntityLiving mob : new EntityLiving[] { new EntityPlatypus(c.w),
                new EntityAlligatorSnappingTurtle(c.w), new EntityAnaconda(c.w), new EntityCrocodile(c.w) }) {
                int top = sea + (mob instanceof EntityCrocodile ? 4 : 3);
                c.w.setBlock(c.x, top - 1, c.z, Blocks.grass);
                c.check(mob, top, true);
                c.w.setBlock(c.x, top, c.z, Blocks.grass);
                c.check(mob, top + 1, false);
                c.fill(top - 1, top, Blocks.air);
            }
            c.w.setBlock(c.x, sea - 2, c.z, Blocks.grass);
            c.check(new EntityToucan(c.w), sea - 1, false);
            c.w.setBlock(c.x, sea - 1, c.z, Blocks.grass);
            c.check(new EntityToucan(c.w), sea, true);
            c.check(new EntityFly(c.w), sea, false);
            EntityBaldEagle eagle = new EntityBaldEagle(c.w);
            c.check(eagle, sea, true);
            c.w.skylightSubtracted = 15;
            c.check(eagle, sea, false);
            c.w.skylightSubtracted = 0;
            c.check(new EntityMudskipper(c.w), sea, false);
            c.w.setBlock(c.x + 1, sea - 1, c.z, Blocks.water);
            c.check(new EntityMudskipper(c.w), sea, true);
            c.w.setBlock(c.x, sea, c.z, Blocks.grass);
            c.check(new EntityFly(c.w), sea + 1, true);
            EntitySpectre spectre = new EntitySpectre(c.w);
            c.check(spectre, sea + 1, true);
            c.check(spectre, c.w.getHeight() - 6, false);
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "mushroom habitats and biome variants at both surface heights")
    public static void habitats(TestContext t) {
        for (int sea : new int[] { 63, 190 }) try (Column c = new Column(t, sea)) {
            c.w.setBlock(c.x, sea - 1, c.z, Blocks.mycelium);
            EntityMungus mungus = new EntityMungus(c.w);
            c.check(mungus, sea, false);
            c.biome(BiomeGenBase.mushroomIsland);
            c.check(mungus, sea, true);
            c.biome(BiomeGenBase.swampland);
            String old = BiomeGenBase.swampland.biomeName;
            try {
                BiomeGenBase.swampland.biomeName = "Fungal Fen";
                c.check(mungus, sea, true);
            } finally {
                BiomeGenBase.swampland.biomeName = old;
            }
            c.w.setBlock(c.x, sea - 1, c.z, Blocks.water);
            EntityCatfish catfish = new EntityCatfish(c.w);
            c.check(catfish, sea - 1, true);
            boolean large = false;
            for (int i = 0; i < 100 && !large; i++) {
                catfish.onSpawnWithEgg(null);
                large = catfish.getCatfishSize() == 2;
            }
            t.check(large, "no large swamp catfish");
            c.biome(BiomeGenBase.frozenOcean);
            EntitySeal seal = new EntitySeal(c.w);
            c.w.setBlock(c.x, sea - 1, c.z, Blocks.stone);
            c.check(seal, sea, false);
            c.w.setBlock(c.x, sea - 1, c.z, Blocks.ice);
            c.check(seal, sea, true);
            seal.onSpawnWithEgg(null);
            t.check(seal.isArctic(), "non-arctic seal");
            c.biome(BiomeGenBase.desert);
            EntityCrocodile croc = new EntityCrocodile(c.w);
            croc.setPosition(c.x + .5, sea, c.z + .5);
            croc.onSpawnWithEgg(null);
            t.check(croc.isDesert(), "wrong crocodile");
            c.biome(BiomeGenBase.mesa);
            EntityGuster guster = new EntityGuster(c.w);
            guster.setPosition(c.x + .5, sea, c.z + .5);
            guster.onSpawnWithEgg(null);
            t.check(guster.getVariant() == 1, "wrong guster");
            c.biome(BiomeGenBase.hell);
            EntityTarantulaHawk hawk = new EntityTarantulaHawk(c.w);
            c.check(hawk, sea, true);
            hawk.onSpawnWithEgg(null);
            t.check(hawk.isNether(), "wrong hawk");
            c.biome(BiomeGenBase.sky);
            c.check(new EntityEnderiophage(c.w), sea, true);
            c.w.setBlock(c.x, sea, c.z, Blocks.stone);
            c.check(new EntityEnderiophage(c.w), sea, false);
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "the chosen chunk generates its pupfish pool below local sea level")
    public static void generatePool(TestContext t) {
        ChunkCoordIntPair before = PupfishChunk.of(t.world());
        if (before != null) t.onEnd(() -> PupfishChunk.set(t.world(), before.chunkXPos, before.chunkZPos));
        for (int sea : new int[] { 63, 190 }) try (Column c = new Column(t, sea)) {
            int cx = c.x >> 4, cz = c.z >> 4;
            int x = cx * 16 + 8, z = cz * 16 + 8;
            PupfishChunk.set(c.w, cx, cz);
            try {
                for (int y = sea - 20; y < sea; y++) c.w.setBlock(x, y, z, Blocks.stone, 0, 2);
                new PupfishChunk().generate(new Random(1), cx, cz, c.w, null, null);
                t.check(c.w.getBlock(x, sea - 14, z) == Blocks.water, "wrong pool height at " + sea);
                t.check(c.w.getBlock(x, sea - 13, z) == Blocks.air, "no air over pool at " + sea);
                Block roof = c.w.getBlock(x, sea - 10, z);
                t.check(roof == Blocks.stone || roof == Blocks.mossy_cobblestone, "no roof at " + sea);
            } finally {
                AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 6, sea - 20, z - 6, x + 7, sea, z + 7);
                for (Object fish : c.w.getEntitiesWithinAABB(EntityDevilsHolePupfish.class, box))
                    ((EntityDevilsHolePupfish) fish).setDead();
                for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++)
                    for (int y = sea - 20; y < sea; y++) c.w.setBlock(x + dx, y, z + dz, Blocks.air, 0, 2);
            }
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "pupfish need a covered pool in their chosen chunk")
    public static void pool(TestContext t) {
        ChunkCoordIntPair before = PupfishChunk.of(t.world());
        if (before != null) t.onEnd(() -> PupfishChunk.set(t.world(), before.chunkXPos, before.chunkZPos));
        for (int sea : new int[] { 63, 190 }) try (Column c = new Column(t, sea)) {
            PupfishChunk.set(c.w, c.x >> 4, c.z >> 4);
            c.fill(sea - 16, sea - 14, Blocks.water);
            EntityDevilsHolePupfish fish = new EntityDevilsHolePupfish(c.w);
            c.check(fish, sea - 15, false);
            c.fill(sea - 10, sea - 1, Blocks.stone);
            c.check(fish, sea - 15, true);
            PupfishChunk.set(c.w, (c.x >> 4) + 1, c.z >> 4);
            c.check(fish, sea - 15, false);
        }
        t.sequence()
            .succeed();
    }
}
