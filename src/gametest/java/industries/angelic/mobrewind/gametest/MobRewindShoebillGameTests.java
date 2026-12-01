package industries.angelic.mobrewind.gametest;

import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityShoebill;

/** The shoebill. */
public final class MobRewindShoebillGameTests {

    private MobRewindShoebillGameTests() {}

    @GameTest(timeout = 400, description = "a shoebill saved in flight and loaded again lands rather than hovering")
    public static void landsAfterLoadingInFlight(TestContext t) {
        t.player("Watcher", 0, -10)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityShoebill flying = t.spawnAt(EntityShoebill::new, 0, 5, 0, false);
        flying.setFlying(true);
        EntityShoebill[] bird = { null };
        t.sequence()
            .waitTicks(2)
            .then(() -> bird[0] = Reload.of(t, flying))
            .then(() -> t.check(bird[0].isFlying(), "it loaded on foot, so this proves nothing"))
            .waitUntil("it lands", () -> !bird[0].isFlying() && bird[0].onGround, 300)
            .then(
                () -> t.check(
                    !t.brain(bird[0])
                        .hasFailed(),
                    "its brain failed"))
            .succeed();
    }
}
