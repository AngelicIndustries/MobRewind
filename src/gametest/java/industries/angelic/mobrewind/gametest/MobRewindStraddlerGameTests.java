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

    @GameTest(timeout = 220, description = "a straddler neither targets nor shoots a creative player in plain sight")
    public static void leavesCreativePlayersAlone(TestContext t) {
        TestPlayer player = t.player("Builder", 6, 0)
            .gameMode(net.minecraft.world.WorldSettings.GameType.CREATIVE);
        EntityStraddler straddler = t.spawn(EntityStraddler::new, -3, 0);
        t.always("it never takes the creative player", () -> straddler.getAttackTarget() != player.entity());
        t.always(
            "nothing is shot at the creative player",
            () -> t.world()
                .getEntitiesWithinAABB(
                    industries.angelic.mobrewind.common.entity.EntityStradpole.class,
                    net.minecraft.util.AxisAlignedBB
                        .getBoundingBox(t.x(-12), t.y(-2), t.z(-12), t.x(12), t.y(10), t.z(12)))
                .isEmpty());
        t.sequence()
            .waitTicks(200)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a straddler's thrown stradpole flies without foreign writes")
    public static void thrownStradpolesHaveNoForeignWrites(TestContext t) {
        TestPlayer player = t.player("Prey", 7, 0)
            .undying();
        EntityStraddler straddler = t.spawn(EntityStraddler::new, -3, 0);
        industries.angelic.mobrewind.common.entity.EntityStradpole[] pole = { null };
        t.sequence()
            .waitUntil("it throws a stradpole", () -> {
                for (Object o : t.world()
                    .getEntitiesWithinAABB(
                        industries.angelic.mobrewind.common.entity.EntityStradpole.class,
                        straddler.boundingBox.expand(12, 8, 12))) {
                    pole[0] = (industries.angelic.mobrewind.common.entity.EntityStradpole) o;
                    return true;
                }
                return false;
            }, 350)
            .waitTicks(10)
            .then(() -> {
                t.check(
                    pole[0].isDead || t.brain(pole[0])
                        .foreignWrites() == 0,
                    "the stradpole counted " + t.brain(pole[0])
                        .foreignWrites() + " foreign writes");
                t.check(
                    t.brain(straddler)
                        .foreignWrites() == 0,
                    "the straddler counted foreign writes");
            })
            .succeed();
    }
}
