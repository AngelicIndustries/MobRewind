package industries.angelic.mobrewind.gametest;

import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityVoidWorm;

/** The void worm: it hunts players who can be hurt, circling, spitting and slamming. */
public final class MobRewindVoidWormGameTests {

    private MobRewindVoidWormGameTests() {}

    private static void runs(TestContext t, EntityVoidWorm worm) {
        t.always(
            "its brain runs",
            () -> !t.brain(worm)
                .hasFailed());
    }

    @GameTest(timeout = 1300, description = "a void worm takes a survival player as its target and hurts them")
    public static void huntsAPlayer(TestContext t) {
        TestPlayer player = t.player("Player", 0, 0)
            .undying();
        EntityVoidWorm worm = t.spawnAt(EntityVoidWorm::new, -10, 8, -10, false);
        runs(t, worm);
        t.sequence()
            .waitUntil("it targets the player", () -> worm.getAttackTarget() == player.entity(), 60)
            .waitUntil("it hurts the player", player::wasHurt, 1200)
            .succeed();
    }

    @GameTest(timeout = 300, description = "a void worm leaves a creative player be")
    public static void leavesCreativePlayersBe(TestContext t) {
        TestPlayer player = t.player("Builder", 0, 0)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityVoidWorm worm = t.spawnAt(EntityVoidWorm::new, -10, 8, -10, false);
        runs(t, worm);
        t.always("it never targets the player", () -> worm.getAttackTarget() != player.entity());
        t.sequence()
            .waitTicks(200)
            .succeed();
    }
}
