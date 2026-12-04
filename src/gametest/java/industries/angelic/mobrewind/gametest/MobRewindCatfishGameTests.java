package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityCatfish;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The catfish: a small one swallows drifting items and spits them up by a sponge, a large one swallows a chicken and
 * spits it up when hurt, glowstone draws it and a bucket keeps all it holds.
 */
public final class MobRewindCatfishGameTests {

    private MobRewindCatfishGameTests() {}

    /** A pool nine blocks across and three deep, walled with glass. */
    private static void pool(TestContext t) {
        t.fill(-5, 0, -5, 5, 3, 5, Blocks.glass);
        t.fill(-4, 0, -4, 4, 2, 4, Blocks.water);
        t.fill(-4, 3, -4, 4, 3, 4, Blocks.air);
    }

    private static EntityCatfish catfish(TestContext t, int size, double x, double z) {
        EntityCatfish catfish = t.spawnAt(EntityCatfish::new, x, 0, z, false);
        catfish.setCatfishSize(size);
        t.always(
            "its brain runs",
            () -> !t.brain(catfish)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(catfish)
                .foreignWrites() == 0);
        return catfish;
    }

    private static void give(EntityCatfish catfish, ItemStack... stacks) {
        NBTTagCompound tag = new NBTTagCompound();
        catfish.writeEntityToNBT(tag);
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < stacks.length; i++) {
            NBTTagCompound slot = new NBTTagCompound();
            slot.setByte("Slot", (byte) i);
            stacks[i].writeToNBT(slot);
            items.appendTag(slot);
        }
        tag.setTag("Items", items);
        catfish.readEntityFromNBT(tag);
    }

    private static int items(TestContext t) {
        int count = 0;
        for (Object o : t.world()
            .getEntitiesWithinAABB(
                EntityItem.class,
                AxisAlignedBB.getBoundingBox(t.x(-5), t.y(-1), t.z(-5), t.x(5), t.y(5), t.z(5))))
            count += ((EntityItem) o).getEntityItem().stackSize;
        return count;
    }

    @GameTest(timeout = 500, description = "a small catfish swims to an item sinking in the water and swallows it")
    public static void swallowsItems(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCatfish catfish = catfish(t, 0, -3, -3);
        t.sequence()
            .then(
                () -> t.world()
                    .spawnEntityInWorld(
                        new EntityItem(t.world(), t.x(3), t.y(1), t.z(3), new ItemStack(Items.wheat_seeds, 5))))
            .waitUntil("it swallows the seeds", () -> catfish.swallowedItems() == 5, 450)
            .then(() -> t.check(items(t) == 0, "the seeds are still in the water"))
            .succeed();
    }

    @GameTest(timeout = 200, description = "a catfish touching a sponge turns to it and spits up everything it holds")
    public static void spitsBySponge(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCatfish catfish = catfish(t, 0, 0, 0);
        t.sequence()
            .then(() -> {
                give(catfish, new ItemStack(Items.wheat_seeds, 5), new ItemStack(Items.bone, 2));
                t.check(catfish.swallowedItems() == 7, "it holds " + catfish.swallowedItems() + " items");
            })
            .then(() -> t.setBlock(1, 0, 0, Blocks.sponge))
            .waitUntil("it spits everything up", () -> catfish.swallowedItems() == 0, 150)
            .then(() -> t.check(items(t) == 7, "only " + items(t) + " items came out"))
            .succeed();
    }

    @GameTest(timeout = 700, description = "a large catfish swallows a chicken in the water and spits it up when hurt")
    public static void largeSwallowsMobs(TestContext t) {
        pool(t);
        TestPlayer hunter = t.player("Hunter", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCatfish catfish = catfish(t, 2, -2, -2);
        EntityChicken chicken = t.spawnAt(EntityChicken::new, 2, 2, 2, true);
        t.sequence()
            .waitUntil("it swallows the chicken", () -> chicken.isDead && "Chicken".equals(catfish.swallowedMob()), 650)
            .then(() -> catfish.attackEntityFrom(DamageSource.causePlayerDamage(hunter.entity()), 1))
            .waitTicks(2)
            .then(() -> {
                t.check(catfish.swallowedMob() == null, "it kept the chicken");
                int chickens = t.world()
                    .getEntitiesWithinAABB(
                        EntityChicken.class,
                        AxisAlignedBB.getBoundingBox(t.x(-5), t.y(-1), t.z(-5), t.x(5), t.y(5), t.z(5)))
                    .size();
                t.check(chickens == 1, chickens + " chickens came out");
            })
            .succeed();
    }

    @GameTest(timeout = 700, description = "a catfish swims to glowstone on the bottom it can see")
    public static void glowstoneFascinates(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.setBlock(3, 0, 3, Blocks.glowstone);
        EntityCatfish catfish = catfish(t, 0, -3, -3);
        t.sequence()
            .waitUntil(
                "it noses up to the glowstone",
                () -> catfish.getDistanceSq(t.x(3), t.y(.5), t.z(3)) < 2.5 * 2.5,
                650)
            .succeed();
    }

    @GameTest(timeout = 40, description = "a bucket keeps a catfish's size, health and swallowed items")
    public static void bucketKeepsEverything(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCatfish catfish = catfish(t, 1, 0, 0);
        t.sequence()
            .then(() -> {
                give(catfish, new ItemStack(Items.bone, 3));
                catfish.setHealth(7);
                ItemStack bucket = catfish.saveToBucket();
                t.check(bucket.getItem() == ModItems.MEDIUM_CATFISH_BUCKET, "a medium catfish filled " + bucket);
                EntityCatfish released = new EntityCatfish(t.world());
                released.loadFromBucket(bucket);
                t.check(released.getCatfishSize() == 1, "it came out size " + released.getCatfishSize());
                t.check(released.getHealth() == 7, "it came out with " + released.getHealth() + " health");
                t.check(released.swallowedItems() == 3, "it came out with " + released.swallowedItems() + " items");
                t.check(released.isFromBucket(), "it doesn't know it came from a bucket");
                EntityCatfish fresh = new EntityCatfish(t.world());
                fresh.loadFromBucket(new ItemStack(ModItems.LARGE_CATFISH_BUCKET));
                t.check(fresh.getCatfishSize() == 2, "an empty large bucket gave size " + fresh.getCatfishSize());
                t.check(fresh.getHealth() == 30, "a fresh large catfish has " + fresh.getHealth() + " health");
            })
            .succeed();
    }
}
