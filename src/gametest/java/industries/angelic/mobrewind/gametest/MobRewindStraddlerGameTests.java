package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityStraddler;

/** The straddler. */
public final class MobRewindStraddlerGameTests {

    private MobRewindStraddlerGameTests() {}

    @GameTest(timeout = 300, description = "a straddler takes a player on a ledge 5 blocks up as its target")
    public static void seesAPlayerOnALedge(TestContext t) {
        t.fill(4, 0, -1, 6, 4, 1, Blocks.stone);
        TestPlayer player = t.player("Prey", 5, 0)
            .undying();
        player.entity()
            .setPositionAndUpdate(t.x(5), t.y(5), t.z(0));
        EntityStraddler straddler = t.spawn(EntityStraddler::new, -3, 0);
        t.sequence()
            .waitUntil("it targets the player", () -> straddler.getAttackTarget() == player.entity(), 250)
            .succeed();
    }
}
