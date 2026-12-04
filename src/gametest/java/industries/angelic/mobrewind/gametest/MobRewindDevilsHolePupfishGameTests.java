package industries.angelic.mobrewind.gametest;

import java.util.Random;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityDevilsHolePupfish;
import industries.angelic.mobrewind.common.entity.PupfishChunk;
import industries.angelic.mobrewind.common.item.ItemEcholocator;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The Devils Hole pupfish: it nibbles moss, pairs chase and leave young, it spawns only in cave water in the pupfish
 * chunk, which generates as a moss-lined cave pool, and the pupfish locator points there.
 */
public final class MobRewindDevilsHolePupfishGameTests {

    private MobRewindDevilsHolePupfishGameTests() {}

    /** A pool nine blocks across and three deep, walled with glass. */
    private static void pool(TestContext t) {
        t.fill(-5, 0, -5, 5, 3, 5, Blocks.glass);
        t.fill(-4, 0, -4, 4, 2, 4, Blocks.water);
        t.fill(-4, 3, -4, 4, 3, 4, Blocks.air);
    }

    private static EntityDevilsHolePupfish pupfish(TestContext t, double x, double z) {
        EntityDevilsHolePupfish pupfish = t.spawnAt(EntityDevilsHolePupfish::new, x, 1, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(pupfish)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(pupfish)
                .foreignWrites() == 0);
        return pupfish;
    }

    /** Keeps the world's pupfish chunk as it was. */
    private static void keepPupfishChunk(TestContext t) {
        ChunkCoordIntPair before = PupfishChunk.of(t.world());
        if (before != null) t.onEnd(() -> PupfishChunk.set(t.world(), before.chunkXPos, before.chunkZPos));
    }

    private static int bx(TestContext t, double dx) {
        return MathHelper.floor_double(t.x(dx));
    }

    private static int by(TestContext t, double dy) {
        return MathHelper.floor_double(t.y(dy));
    }

    private static int bz(TestContext t, double dz) {
        return MathHelper.floor_double(t.z(dz));
    }

    @GameTest(timeout = 600, description = "a pupfish swims to mossy cobblestone it can see and nibbles it")
    public static void nibblesMoss(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.fill(2, 0, 2, 4, 0, 4, Blocks.mossy_cobblestone);
        EntityDevilsHolePupfish pupfish = pupfish(t, -3, -3);
        t.sequence()
            .waitUntil(
                "it nibbles the moss",
                () -> pupfish.getFeedingTime() > 0 && pupfish.getFeedingPos() != null,
                550)
            .succeed();
    }

    @GameTest(timeout = 400, description = "two pupfish pair up and chase each other")
    public static void pairsChase(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityDevilsHolePupfish first = pupfish(t, -2, 0), second = pupfish(t, 2, 0);
        t.sequence()
            .waitUntil("they chase each other", () -> first.isChasing() && second.isChasing(), 350)
            .succeed();
    }

    @GameTest(timeout = 1700, description = "a pair that has fed well leaves a young pupfish when its chase ends")
    public static void fedPairsLeaveYoung(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityDevilsHolePupfish first = pupfish(t, -2, 0), second = pupfish(t, 2, 0);
        NBTTagCompound tag = new NBTTagCompound();
        first.writeEntityToNBT(tag);
        tag.setBoolean("BreedNextChase", true);
        first.readEntityFromNBT(tag);
        t.sequence()
            .waitUntil("a young pupfish appears", () -> {
                for (Object o : t.world()
                    .getEntitiesWithinAABB(
                        EntityDevilsHolePupfish.class,
                        AxisAlignedBB.getBoundingBox(t.x(-5), t.y(-1), t.z(-5), t.x(5), t.y(5), t.z(5))))
                    if (((EntityDevilsHolePupfish) o).isChild()) return true;
                return false;
            }, 1650)
            .succeed();
    }

    @GameTest(timeout = 40, description = "pupfish spawn only in cave water in the pupfish chunk")
    public static void spawnOnlyInThePupfishChunk(TestContext t) {
        keepPupfishChunk(t);
        t.fill(-3, 0, -3, 3, 4, 3, Blocks.stone);
        t.fill(-2, 0, -2, 2, 2, 2, Blocks.water);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityDevilsHolePupfish pupfish = new EntityDevilsHolePupfish(t.world());
        pupfish.setLocationAndAngles(t.x(0), t.y(0), t.z(0), 0, 0);
        int cx = bx(t, 0) >> 4, cz = bz(t, 0) >> 4;
        t.sequence()
            .then(() -> {
                PupfishChunk.set(t.world(), cx, cz);
                boolean spawned = false;
                // The spawn roll is random only when spawn rolls are set; try a few times anyway.
                for (int i = 0; i < 20 && !spawned; i++) spawned = pupfish.getCanSpawnHere();
                t.check(spawned, "it won't spawn in the cave pool in its chunk");
                PupfishChunk.set(t.world(), cx + 4, cz);
                t.check(!pupfish.getCanSpawnHere(), "it spawns outside the pupfish chunk");
                PupfishChunk.set(t.world(), cx, cz);
                t.fill(-3, 3, -3, 3, 4, 3, Blocks.air);
                t.check(!pupfish.getCanSpawnHere(), "it spawns in water open to the sky");
            })
            .succeed();
    }

    @GameTest(
        timeout = 40,
        description = "the pupfish chunk's pool is a roofed cave pool lined with moss, with pupfish")
    public static void hollowMakesACavePool(TestContext t) {
        // The arena is rebuilt only ten blocks up; stone above that would roof over later tests.
        t.fill(-7, 0, -7, 7, 9, 7, Blocks.stone);
        t.player("Watcher", 0, -9)
            .gameMode(WorldSettings.GameType.CREATIVE);
        int x = bx(t, 0), y = by(t, 4), z = bz(t, 0);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 7, y - 6, z - 7, x + 8, y + 7, z + 8);
        t.onEnd(() -> {
            for (Object o : t.world()
                .getEntitiesWithinAABB(EntityDevilsHolePupfish.class, box)) ((EntityDevilsHolePupfish) o).setDead();
        });
        t.sequence()
            .then(() -> {
                PupfishChunk.hollow(t.world(), new Random(1), x, y, z);
                int water = 0, air = 0, moss = 0;
                for (int dx = -6; dx <= 6; dx++) for (int dy = -4; dy <= 5; dy++) for (int dz = -6; dz <= 6; dz++) {
                    net.minecraft.block.Block block = t.world()
                        .getBlock(x + dx, y + dy, z + dz);
                    if (block == Blocks.water) water++;
                    else if (block == Blocks.air) air++;
                    else if (block == Blocks.mossy_cobblestone) moss++;
                }
                t.check(water > 100, "only " + water + " water");
                t.check(air > 100, "only " + air + " air");
                t.check(moss > 20, "only " + moss + " moss");
                t.check(
                    !t.world()
                        .canBlockSeeTheSky(x, y + 1, z),
                    "the pool is open to the sky");
                int pupfish = t.world()
                    .getEntitiesWithinAABB(EntityDevilsHolePupfish.class, box)
                    .size();
                t.check(pupfish == 5, pupfish + " pupfish in the pool");
            })
            .succeed();
    }

    @GameTest(timeout = 40, description = "a pupfish locator points at the pupfish chunk and falls silent inside it")
    public static void locatorPointsAtTheChunk(TestContext t) {
        keepPupfishChunk(t);
        EntityPlayer player = t.player("Seeker", 0, 0)
            .gameMode(WorldSettings.GameType.CREATIVE)
            .entity();
        ItemEcholocator locator = (ItemEcholocator) ModItems.PUPFISH_LOCATOR;
        ItemStack stack = new ItemStack(locator);
        int cx = bx(t, 0) >> 4, cz = bz(t, 0) >> 4;
        t.sequence()
            .then(() -> {
                PupfishChunk.set(t.world(), cx + 5, cz - 3);
                ChunkPosition found = locator.find(t.world(), player, stack);
                t.check(found != null, "it found nothing");
                t.check(
                    found.chunkPosX >> 4 == cx + 5 && found.chunkPosZ >> 4 == cz - 3,
                    "it points at " + found.chunkPosX + ", " + found.chunkPosZ);
                PupfishChunk.set(t.world(), cx, cz);
                t.check(locator.find(t.world(), player, stack) == null, "it points somewhere inside the chunk");
            })
            .succeed();
    }

    @GameTest(timeout = 40, description = "a bucket keeps a pupfish's size, youth and health")
    public static void bucketKeepsPupfish(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityDevilsHolePupfish pupfish = pupfish(t, 0, 0);
        t.sequence()
            .then(() -> {
                pupfish.setPupfishScale(.7F);
                pupfish.setBabyAge(-1000);
                pupfish.setHealth(1);
                EntityDevilsHolePupfish released = new EntityDevilsHolePupfish(t.world());
                released.loadFromBucket(pupfish.saveToBucket());
                t.check(released.getPupfishScale() == .7F, "it came out " + released.getPupfishScale() + " big");
                t.check(released.getBabyAge() == -1000, "it came out aged " + released.getBabyAge());
                t.check(released.getHealth() == 1, "it came out with " + released.getHealth() + " health");
                t.check(released.isFromBucket(), "it doesn't know it came from a bucket");
            })
            .succeed();
    }
}
