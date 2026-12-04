package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.entity.EntityRockyRoller;

/** The rocky roller: it rolls into players, sets off earthquakes against walls, and its spines hurt its hitters. */
public final class MobRewindRockyRollerGameTests {

    private MobRewindRockyRollerGameTests() {}

    private static EntityRockyRoller roller(TestContext t, double x, double z) {
        EntityRockyRoller roller = t.spawn(EntityRockyRoller::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(roller)
                .hasFailed());
        t.always(
            "nothing but its motor and its roll turn it",
            () -> t.brain(roller)
                .foreignWrites() == 0);
        return roller;
    }

    @GameTest(timeout = 500, description = "a rocky roller rolls into a player")
    public static void rollsIntoPlayers(TestContext t) {
        TestPlayer player = t.player("Victim", 0, 0)
            .undying();
        EntityRockyRoller roller = roller(t, 8, 0);
        boolean[] rolled = new boolean[1];
        t.always("tracking", () -> {
            rolled[0] |= roller.isRolling();
            return true;
        });
        t.sequence()
            .waitUntil("it rolls into the player", () -> rolled[0] && player.wasHurt(), 450)
            .succeed();
    }

    @GameTest(
        timeout = 500,
        description = "a rocky roller rolling at a player behind a wall shakes them with an earthquake")
    public static void wallsSetOffEarthquakes(TestContext t) {
        t.fill(3, 0, -3, 3, 2, 3, Blocks.stone);
        TestPlayer player = t.player("Victim", 5, 0)
            .undying();
        roller(t, -2, 0);
        t.sequence()
            .waitUntil(
                "the player shakes",
                () -> player.entity()
                    .isPotionActive(ModEffects.EARTHQUAKE),
                450)
            .succeed();
    }

    @GameTest(timeout = 100, description = "hitting a rocky roller that stands still hurts the hitter")
    public static void spinesHurtItsHitters(TestContext t) {
        TestPlayer player = t.player("Attacker", 0, -2)
            .undying();
        EntityRockyRoller roller = roller(t, 0, 0);
        // Its spines only prick while it keeps still, so it mustn't set off at the player first.
        t.turnOff(roller, "players");
        t.turnOff(roller, "rollIdle");
        t.turnOff(roller, "stroll");
        t.sequence()
            .waitTicks(5)
            .then(() -> player.attack(roller))
            .waitUntil("its spines hurt the player", player::wasHurt, 3)
            .succeed();
    }
}
