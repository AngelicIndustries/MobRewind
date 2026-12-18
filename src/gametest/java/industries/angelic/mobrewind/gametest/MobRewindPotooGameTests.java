package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityFly;
import industries.angelic.mobrewind.common.entity.EntityPotoo;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The potoo: it perches on the edge of a log, asleep by day, swallows flies, and sits on a falconry glove until the
 * glove is swung.
 */
public final class MobRewindPotooGameTests {

    private MobRewindPotooGameTests() {}

    private static void runs(TestContext t, EntityPotoo potoo) {
        t.always(
            "its brain runs",
            () -> !t.brain(potoo)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(potoo)
                .foreignWrites() == 0);
    }

    @GameTest(timeout = 600, description = "a potoo on a log settles on its edge, asleep if it is day")
    public static void perchesOnALog(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.setBlock(0, 0, 0, Blocks.log);
        EntityPotoo potoo = t.spawnAt(EntityPotoo::new, 0, 1, 0, false);
        runs(t, potoo);
        t.turnOff(potoo, "flyIdle");
        t.sequence()
            .waitUntil("it perches", potoo::isPerching, 550)
            .waitTicks(20)
            .then(() -> {
                t.check(potoo.isPerching(), "it doesn't stay perched");
                t.check(
                    potoo.isSleeping() == t.world()
                        .isDaytime(),
                    "it sleeps by night or wakes by day");
                double dx = potoo.posX - t.x(0) - .5, dz = potoo.posZ - t.z(0) - .5;
                t.check(dx * dx + dz * dz > .04, "it sits in the middle, not on an edge");
            })
            .succeed();
    }

    @GameTest(timeout = 1100, description = "a potoo swallows a fly whole")
    public static void swallowsFlies(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityPotoo potoo = t.spawn(EntityPotoo::new, 0, 0);
        runs(t, potoo);
        EntityFly fly = t.spawn(EntityFly::new, 3, 0);
        // Keep both in sight until the random target check. The chase itself is unrestricted.
        t.turnOff(potoo, "flyIdle");
        t.turnOff(fly, "wander");
        t.sequence()
            // One chance in fifty a check, and it must reach the fly: a slow, random pick.
            .waitUntil("it goes for the fly", () -> potoo.getAttackTarget() == fly, 800)
            .then(() -> {
                t.brain(potoo)
                    .toggleActivity("flyIdle");
                t.brain(fly)
                    .toggleActivity("wander");
            })
            .waitUntil("it swallows the fly", () -> fly.isDead, 250)
            .succeed();
    }

    @GameTest(timeout = 100, description = "a potoo hops onto a falconry glove and leaves it when the glove is swung")
    public static void sitsOnAFalconryGlove(TestContext t) {
        TestPlayer falconer = t.player("Falconer", 0, 0)
            .undying();
        falconer.entity()
            .setCurrentItemOrArmor(0, new ItemStack(ModItems.FALCONRY_GLOVE));
        EntityPotoo potoo = t.spawn(EntityPotoo::new, 1.5, 0);
        runs(t, potoo);
        t.sequence()
            .then(() -> t.check(potoo.interact(falconer.entity()), "it won't hop on"))
            .waitTicks(10)
            .then(() -> {
                t.check(potoo.perchOwner() == falconer.entity(), "it isn't on the glove");
                t.check(potoo.getDistanceToEntity(falconer.entity()) < 1.5, "it sits away from its falconer");
                t.check(
                    ModItems.FALCONRY_GLOVE.onEntitySwing(
                        falconer.entity(),
                        falconer.entity()
                            .getHeldItem()),
                    "the swing doesn't reach it");
                t.check(potoo.perchOwner() == null && potoo.isFlying(), "it stays on the glove");
            })
            .succeed();
    }
}
