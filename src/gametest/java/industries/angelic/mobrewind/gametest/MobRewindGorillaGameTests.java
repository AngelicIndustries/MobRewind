package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityGorilla;

/** The gorilla. */
public final class MobRewindGorillaGameTests {

    private MobRewindGorillaGameTests() {}

    @GameTest(timeout = 600, description = "a gorilla forages: it goes to leaves nearby and breaks them")
    public static void breaksLeaves(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        // The runner keeps mobs from griefing; breaking leaves is griefing.
        t.world()
            .getGameRules()
            .setOrCreateGameRule("mobGriefing", "true");
        t.onEnd(
            () -> t.world()
                .getGameRules()
                .setOrCreateGameRule("mobGriefing", "false"));
        t.setBlock(5, 0, 0, Blocks.leaves);
        EntityGorilla gorilla = t.spawn(EntityGorilla::new, -3, 0);
        // A random rest can preempt foraging for up to 549 ticks, longer than this test.
        t.turnOff(gorilla, "sit");
        t.always(
            "its brain runs",
            () -> !t.brain(gorilla)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(gorilla)
                .foreignWrites() == 0);
        t.sequence()
            .waitUntil(
                "the leaves are broken",
                () -> t.world()
                    .getBlock((int) Math.floor(t.x(5)), (int) t.y(0), (int) Math.floor(t.z(0))) == Blocks.air,
                500)
            .succeed();
    }
}
