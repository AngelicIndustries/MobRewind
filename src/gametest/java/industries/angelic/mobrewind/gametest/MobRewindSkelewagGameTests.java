package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntitySkelewag;

/** The skelewag: it charges a swimmer and stabs them, and flops about on land. */
public final class MobRewindSkelewagGameTests {

    private MobRewindSkelewagGameTests() {}

    /** A pool fifteen blocks across and five deep, walled with glass. */
    private static void pool(TestContext t) {
        t.fill(-8, 0, -8, 8, 5, 8, Blocks.glass);
        t.fill(-7, 0, -7, 7, 4, 7, Blocks.water);
        t.fill(-7, 5, -7, 7, 5, 7, Blocks.air);
    }

    private static EntitySkelewag skelewag(TestContext t, double x, double y, double z) {
        EntitySkelewag skelewag = t.spawnAt(EntitySkelewag::new, x, y, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(skelewag)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(skelewag)
                .foreignWrites() == 0);
        return skelewag;
    }

    @GameTest(timeout = 400, description = "a skelewag charges a swimmer and stabs them")
    public static void stabsSwimmers(TestContext t) {
        pool(t);
        EntitySkelewag skelewag = skelewag(t, -5, 1, 0);
        TestPlayer swimmer = t.player("Swimmer", 5, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL)
            .undying();
        swimmer.entity()
            .setPositionAndUpdate(t.x(5), t.y(1), t.z(0));
        t.sequence()
            .waitUntil("it goes for the swimmer", () -> skelewag.getAttackTarget() == swimmer.entity(), 100)
            .waitUntil("it stabs the swimmer", swimmer::wasHurt, 250)
            .succeed();
    }

    @GameTest(timeout = 100, description = "a skelewag on dry land flops about")
    public static void flopsOnLand(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntitySkelewag skelewag = skelewag(t, 0, 0, 0);
        double startY = skelewag.posY;
        t.sequence()
            .waitUntil("it bounces", () -> skelewag.posY > startY + .5, 80)
            .succeed();
    }
}
