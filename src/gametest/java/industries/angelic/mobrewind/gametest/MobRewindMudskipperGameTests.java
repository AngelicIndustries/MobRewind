package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityMudBall;
import industries.angelic.mobrewind.common.entity.EntityMudskipper;
import industries.angelic.mobrewind.common.item.ModItems;

/** The mudskipper: lobster tails tame it, it spits mud at its foe, two square up to each other, and it buckets. */
public final class MobRewindMudskipperGameTests {

    private MobRewindMudskipperGameTests() {}

    private static EntityMudskipper mudskipper(TestContext t, double x, double z) {
        EntityMudskipper mudskipper = t.spawn(EntityMudskipper::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(mudskipper)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(mudskipper)
                .foreignWrites() == 0);
        return mudskipper;
    }

    private static void rested(EntityMudskipper mudskipper) {
        NBTTagCompound tag = new NBTTagCompound();
        mudskipper.writeEntityToNBT(tag);
        tag.setInteger("DisplayCooldown", 0);
        mudskipper.readEntityFromNBT(tag);
    }

    @GameTest(timeout = 60, description = "lobster tails tame a mudskipper, which then follows its tamer")
    public static void lobsterTailsTameIt(TestContext t) {
        TestPlayer tamer = t.player("Tamer", 0, 2)
            .gameMode(WorldSettings.GameType.SURVIVAL)
            .undying();
        EntityMudskipper mudskipper = mudskipper(t, 0, 0);
        t.sequence()
            .then(() -> {
                for (int i = 0; i < 30 && !mudskipper.isTamed(); i++) {
                    tamer.entity()
                        .setCurrentItemOrArmor(0, new ItemStack(ModItems.LOBSTER_TAIL));
                    t.check(mudskipper.interact(tamer.entity()), "it won't take the lobster tail");
                }
                t.check(mudskipper.isTamed() && mudskipper.func_152114_e(tamer.entity()), "it isn't tamed");
                t.check(mudskipper.shouldFollow(), "it doesn't follow its tamer");
            })
            .succeed();
    }

    @GameTest(timeout = 300, description = "a mudskipper spits mud at a pig it fights")
    public static void spitsMud(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMudskipper mudskipper = mudskipper(t, -3, 0);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 4, 0);
        boolean[] spat = new boolean[1];
        t.always("watching for mud", () -> {
            if (!t.world()
                .getEntitiesWithinAABB(EntityMudBall.class, mudskipper.boundingBox.expand(10, 10, 10))
                .isEmpty()) spat[0] = true;
            return true;
        });
        t.sequence()
            .then(() -> mudskipper.setAttackTarget(pig))
            .waitUntil("it spits mud", () -> spat[0], 200)
            .succeed();
    }

    @GameTest(timeout = 400, description = "two rested mudskippers square up to each other")
    public static void squareUp(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMudskipper first = mudskipper(t, -2, 0), second = mudskipper(t, 2, 0);
        // Keep both candidates in the 16-block search area while they roll for a display.
        for (EntityMudskipper fish : new EntityMudskipper[] { first, second }) {
            rested(fish);
            t.turnOff(fish, "stroll");
            t.turnOff(fish, "swim");
        }
        t.sequence()
            .waitUntil("they display", () -> first.isDisplaying() && second.isDisplaying(), 350)
            .succeed();
    }

    @GameTest(timeout = 60, description = "a water bucket scoops up a mudskipper")
    public static void bucketsUp(TestContext t) {
        TestPlayer player = t.player("Scooper", 0, 2)
            .gameMode(WorldSettings.GameType.SURVIVAL)
            .undying();
        player.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Items.water_bucket));
        EntityMudskipper mudskipper = mudskipper(t, 0, 0);
        t.sequence()
            .then(() -> {
                t.check(mudskipper.interact(player.entity()), "the bucket won't take it");
                t.check(mudskipper.isDead, "it is still there");
                ItemStack bucket = player.entity()
                    .getHeldItem();
                t.check(bucket != null && bucket.getItem() == ModItems.MUDSKIPPER_BUCKET, "no mudskipper bucket");
            })
            .succeed();
    }
}
