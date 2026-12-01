package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityElephant;

/** The elephant. */
public final class MobRewindElephantGameTests {

    private MobRewindElephantGameTests() {}

    @GameTest(timeout = 900, description = "an elephant forages: it goes to a hay bale nearby and breaks it")
    public static void foragesHay(TestContext t) {
        // The runner keeps mobs from griefing; foraging a block is griefing.
        t.world()
            .getGameRules()
            .setOrCreateGameRule("mobGriefing", "true");
        t.onEnd(
            () -> t.world()
                .getGameRules()
                .setOrCreateGameRule("mobGriefing", "false"));
        t.player("Watcher", 0, -16)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.setBlock(7, 0, 0, Blocks.hay_block);
        EntityElephant elephant = t.spawn(EntityElephant::new, -4, 0);
        t.always(
            "its brain runs",
            () -> !t.brain(elephant)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(elephant)
                .foreignWrites() == 0);
        t.sequence()
            .waitUntil(
                "the hay is broken",
                () -> t.world()
                    .getBlock((int) Math.floor(t.x(7)), (int) t.y(0), (int) Math.floor(t.z(0))) == Blocks.air,
                800)
            .succeed();
    }
}
