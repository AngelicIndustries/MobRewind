package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityCow;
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

    @GameTest(
        timeout = 200,
        description = "leafcutter ants fighting cows that die on the ticks between their goal checks stop cleanly")
    public static void dropsADeadTarget(TestContext t) {
        watcher(t);
        EntityLeafcutterAnt[] ants = { t.spawn(EntityLeafcutterAnt::new, -2, 0),
            t.spawn(EntityLeafcutterAnt::new, -2, 4) };
        EntityCow[] cows = { t.spawnVanilla(EntityCow::new, 2, 0), t.spawnVanilla(EntityCow::new, 2, 4) };
        for (EntityLeafcutterAnt ant : ants) runs(t, ant);
        t.sequence()
            .then(() -> {
                ants[0].angerAt(cows[0]);
                ants[1].angerAt(cows[1]);
            })
            .waitTicks(20)
            // One dies a tick after the other, so one of them dies between its ant's checks.
            .then(cows[0]::setDead)
            .waitTicks(1)
            .then(cows[1]::setDead)
            .waitTicks(20)
            .then(() -> t.check(ants[0].getAttackTarget() == null && ants[1].getAttackTarget() == null, "still angry"))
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

    @GameTest(description = "a bite deals damage on animation frame six, after the full windup")
    public static void biteFrame(TestContext t) {
        EntityLeafcutterAnt ant = t.spawn(EntityLeafcutterAnt::new, 0, 0);
        EntityCow cow = t.spawnVanilla(EntityCow::new, 0, 1);
        ant.setAttackTarget(cow);
        t.check(ant.attackEntityAsMob(cow), "no bite started");
        ant.setAnimationTick(5);
        ant.onUpdate();
        t.check(cow.hurtTime == 0 && ant.getAnimationTick() == 6, "bite landed during windup");
        ant.onUpdate();
        t.check(cow.hurtTime > 0, "missed frame six");
        t.sequence()
            .succeed();
    }

    @GameTest(timeout = 60, description = "a leafcutter ant leaves the caravan of an ant whose chunk unloaded")
    public static void leavesAnUnloadedCaravan(TestContext t) {
        EntityLeafcutterAnt head = t.spawn(EntityLeafcutterAnt::new, 3, 0),
            ant = t.spawn(EntityLeafcutterAnt::new, 0, 0);
        t.sequence()
            .then(() -> {
                t.check(ant.joinCaravan(head), "it can't join");
                t.world()
                    .unloadEntities(java.util.Collections.singletonList(head));
            })
            .waitUntil("it leaves", () -> ant.getCaravanHead() == null, 40)
            .succeed();
    }
}
