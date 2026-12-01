package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityDropBear;

/** The drop bear: it hangs from a ceiling, creeps over its prey and drops on it. */
public final class MobRewindDropBearGameTests {

    private MobRewindDropBearGameTests() {}

    /** A stone ceiling 6 blocks up over the arena's middle, and a bear hanging from it at {@code dx, dz}. */
    private static EntityDropBear hanging(TestContext t, double dx, double dz) {
        t.fill(-10, 6, -10, 10, 6, 10, Blocks.stone);
        EntityDropBear bear = t.spawnAt(EntityDropBear::new, dx, 6 - 1.5, dz, false);
        bear.setUpsideDown(true);
        return bear;
    }

    @GameTest(timeout = 500, description = "a drop bear on a ceiling creeps over a player below and drops on them")
    public static void dropsOnPrey(TestContext t) {
        EntityDropBear bear = hanging(t, -6, 0);
        TestPlayer prey = t.player("Prey", 5, 0)
            .undying();
        t.always(
            "its brain runs",
            () -> !t.brain(bear)
                .hasFailed());
        t.sequence()
            .waitUntil("it lets go of the ceiling", () -> !bear.isUpsideDown(), 300)
            .waitUntil("it hurts the player", prey::wasHurt, 150)
            .succeed();
    }

    @GameTest(timeout = 200, description = "a drop bear saved on a ceiling and loaded again still hangs from it")
    public static void hangsOnAfterLoading(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityDropBear[] bear = { hanging(t, 0, 0) };
        t.sequence()
            .waitTicks(20)
            .then(() -> t.check(bear[0].isUpsideDown(), "it never took hold of the ceiling"))
            .then(() -> bear[0] = Reload.of(t, bear[0]))
            .waitTicks(60)
            .then(() -> t.check(bear[0].isUpsideDown() && bear[0].boundingBox.maxY > t.y(5.8), "it fell after loading"))
            .succeed();
    }
}
