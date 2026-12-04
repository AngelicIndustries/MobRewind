package industries.angelic.mobrewind.gametest;

import net.minecraft.block.BlockJukebox;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityRainFrog;
import industries.angelic.mobrewind.common.item.ModItems;

/** The rain frog: it burrows in sand, snaps up insects, puffs up when dug up, and dances in the rain. */
public final class MobRewindRainFrogGameTests {

    private MobRewindRainFrogGameTests() {}

    private static void runs(TestContext t, EntityRainFrog frog) {
        t.always(
            "its brain runs",
            () -> !t.brain(frog)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(frog)
                .foreignWrites() == 0);
    }

    private static void watch(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    @GameTest(timeout = 700, description = "rain frogs on a sand patch burrow into it and keep still there")
    public static void burrowsInSand(TestContext t) {
        watch(t);
        t.fill(-6, -1, -6, 6, -1, 6, Blocks.sand);
        EntityRainFrog[] frogs = new EntityRainFrog[4];
        for (int i = 0; i < frogs.length; i++) {
            frogs[i] = t.spawn(EntityRainFrog::new, i % 2 * 4 - 2, i / 2 * 4 - 2);
            // Wandering takes them off the sand before the one in 200 roll to burrow comes up.
            t.turnOff(frogs[i], "wander");
            runs(t, frogs[i]);
        }
        EntityRainFrog[] burrowed = new EntityRainFrog[1];
        double[] at = new double[2];
        t.sequence()
            .waitUntil("one burrows", () -> {
                for (EntityRainFrog frog : frogs) if (frog.isBurrowed()) burrowed[0] = frog;
                return burrowed[0] != null;
            }, 600)
            .then(() -> {
                at[0] = burrowed[0].posX;
                at[1] = burrowed[0].posZ;
            })
            .waitTicks(30)
            .then(
                () -> t.check(
                    !burrowed[0].isBurrowed()
                        || Math.abs(burrowed[0].posX - at[0]) + Math.abs(burrowed[0].posZ - at[1]) < .05,
                    "it moves while burrowed"))
            .succeed();
    }

    @GameTest(timeout = 300, description = "a hurt rain frog snaps up a maggot off the ground and heals")
    public static void snapsUpInsects(TestContext t) {
        watch(t);
        EntityRainFrog frog = t.spawn(EntityRainFrog::new, 0, 0);
        runs(t, frog);
        EntityItem[] maggot = new EntityItem[1];
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                frog.setHealth(2);
                maggot[0] = new EntityItem(
                    t.world(),
                    frog.posX + 2.5,
                    frog.posY + .5,
                    frog.posZ,
                    new ItemStack(ModItems.MAGGOT));
                t.world()
                    .spawnEntityInWorld(maggot[0]);
            })
            .waitUntil("it eats the maggot", () -> !maggot[0].isEntityAlive(), 250)
            .then(() -> t.check(frog.getHealth() > 2, "it doesn't heal"))
            .succeed();
    }

    @GameTest(timeout = 100, description = "a rain frog dug at with a shovel puffs up and stays from then on")
    public static void puffsUpWhenDugUp(TestContext t) {
        TestPlayer digger = t.player("Digger", 0, -2);
        EntityRainFrog frog = t.spawn(EntityRainFrog::new, 0, 0);
        runs(t, frog);
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                digger.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.iron_shovel));
                t.check(frog.interact(digger.entity()), "the shovel does nothing");
                t.check(frog.getStanceTime() > 0, "it doesn't puff up");
                t.check(frog.isDisturbed(), "it can still despawn");
            })
            .succeed();
    }

    @GameTest(timeout = 600, description = "a rain frog dances to a record, holds still, then brings the rain")
    public static void dancesUpTheRain(TestContext t) {
        watch(t);
        EntityRainFrog frog = t.spawn(EntityRainFrog::new, 0, 0);
        runs(t, frog);
        t.setBlock(2, 0, 0, Blocks.jukebox);
        int x = MathHelper.floor_double(t.x(2)), y = MathHelper.floor_double(t.y(0)),
            z = MathHelper.floor_double(t.z(0));
        double[] at = new double[2];
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                t.check(
                    !t.world()
                        .getWorldInfo()
                        .isRaining(),
                    "it rains already");
                ((BlockJukebox) Blocks.jukebox).func_149926_b(t.world(), x, y, z, new ItemStack(Items.record_cat));
            })
            .waitUntil("it dances", () -> frog.getDanceTime() > 0, 40)
            .waitTicks(10)
            .then(() -> {
                at[0] = frog.posX;
                at[1] = frog.posZ;
            })
            .waitTicks(40)
            .then(
                () -> t.check(
                    Math.abs(frog.posX - at[0]) + Math.abs(frog.posZ - at[1]) < .05,
                    "it walks off while dancing"))
            .waitUntil(
                "it brings the rain",
                () -> t.world()
                    .getWorldInfo()
                    .isRaining(),
                460)
            .succeed();
    }
}
