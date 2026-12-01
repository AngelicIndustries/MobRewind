package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.entity.EntityLeafcutterAnt;
import industries.angelic.mobrewind.common.item.ModItems;

/** The leafcutter ant: it cuts leaves, climbing to them, carries a leaf home, fights back and follows its food. */
public final class MobRewindLeafcutterAntGameTests {

    private MobRewindLeafcutterAntGameTests() {}

    private static void watcher(TestContext t) {
        t.player("Watcher", 0, -16)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    private static void runs(TestContext t, EntityLeafcutterAnt ant) {
        t.always(
            "its brain runs",
            () -> !t.brain(ant)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(ant)
                .foreignWrites() == 0);
    }

    @GameTest(timeout = 400, description = "a leafcutter ant walks to leaves on the ground and cuts one")
    public static void cutsALeaf(TestContext t) {
        watcher(t);
        t.setBlock(5, 0, 0, Blocks.leaves);
        EntityLeafcutterAnt ant = t.spawn(EntityLeafcutterAnt::new, -2, 0);
        runs(t, ant);
        t.sequence()
            .waitUntil("it carries a leaf", ant::hasLeaf, 300)
            .succeed();
    }

    @GameTest(timeout = 500, description = "a leafcutter ant climbs a pillar to the leaves on top and cuts one")
    public static void climbsToALeaf(TestContext t) {
        watcher(t);
        t.fill(4, 0, 0, 4, 2, 0, Blocks.stone);
        t.setBlock(4, 3, 0, Blocks.leaves);
        EntityLeafcutterAnt ant = t.spawn(EntityLeafcutterAnt::new, -2, 0);
        runs(t, ant);
        t.sequence()
            .waitUntil("it carries a leaf", ant::hasLeaf, 400)
            .succeed();
    }

    @GameTest(timeout = 500, description = "a leafcutter ant carrying a leaf walks home into its anthill")
    public static void carriesALeafHome(TestContext t) {
        watcher(t);
        t.setBlock(6, -1, 0, ModBlocks.LEAFCUTTER_ANTHILL);
        EntityLeafcutterAnt ant = t.spawn(EntityLeafcutterAnt::new, -2, 0);
        ant.setHivePos(
            MathHelper.floor_double(t.x(6)),
            MathHelper.floor_double(t.y(-1)),
            MathHelper.floor_double(t.z(0)));
        ant.setLeaf(true);
        t.always(
            "its brain runs",
            () -> !ant.isEntityAlive() || !t.brain(ant)
                .hasFailed());
        t.sequence()
            .waitUntil("it went in", () -> !ant.isEntityAlive(), 400)
            .then(() -> t.check(ant.getHealth() > 0, "it died"))
            .succeed();
    }

    @GameTest(timeout = 300, description = "a leafcutter ant bites a player who hits it")
    public static void bitesBack(TestContext t) {
        TestPlayer player = t.player("Player", 2, 0)
            .undying();
        EntityLeafcutterAnt ant = t.spawn(EntityLeafcutterAnt::new, -1, 0);
        runs(t, ant);
        t.sequence()
            .waitTicks(10)
            .then(() -> ant.attackEntityFrom(DamageSource.causePlayerDamage(player.entity()), 1))
            .waitUntil("it bit the player", player::wasHurt, 200)
            .succeed();
    }

    @GameTest(timeout = 300, description = "a leafcutter ant comes to a player holding gongylidia")
    public static void comesToItsFood(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 6, 0);
        feeder.entity()
            .setCurrentItemOrArmor(0, new ItemStack(ModItems.GONGYLIDIA));
        EntityLeafcutterAnt ant = t.spawn(EntityLeafcutterAnt::new, 0, 0);
        runs(t, ant);
        t.sequence()
            .waitUntil("it is near the player", () -> feeder.distanceTo(ant) < 2.5, 200)
            .succeed();
    }
}
