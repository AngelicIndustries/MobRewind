package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.entity.EntitySeaBear;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The sea bear: it goes for a swimmer in a sombrero, points and swims off from one who steps onto a sand circle, and
 * flops about on land.
 */
public final class MobRewindSeaBearGameTests {

    private MobRewindSeaBearGameTests() {}

    /** A pool fifteen blocks across and five deep, walled with glass. */
    private static void pool(TestContext t) {
        t.fill(-8, 0, -8, 8, 5, 8, Blocks.glass);
        t.fill(-7, 0, -7, 7, 4, 7, Blocks.water);
        t.fill(-7, 5, -7, 7, 5, 7, Blocks.air);
    }

    private static EntitySeaBear bear(TestContext t, double x, double y, double z) {
        EntitySeaBear bear = t.spawnAt(EntitySeaBear::new, x, y, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(bear)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(bear)
                .foreignWrites() == 0);
        return bear;
    }

    private static TestPlayer swimmer(TestContext t, double x, double z) {
        TestPlayer swimmer = t.player("Swimmer", x, z)
            .gameMode(WorldSettings.GameType.SURVIVAL)
            .undying();
        swimmer.entity()
            .setCurrentItemOrArmor(4, new ItemStack(ModItems.SOMBRERO));
        swimmer.entity()
            .setPositionAndUpdate(t.x(x), t.y(1), t.z(z));
        return swimmer;
    }

    @GameTest(timeout = 400, description = "a sea bear goes for a swimmer in a sombrero and mauls them")
    public static void maulsSombreroSwimmers(TestContext t) {
        pool(t);
        EntitySeaBear bear = bear(t, -4, 1, 0);
        TestPlayer swimmer = swimmer(t, 4, 0);
        t.sequence()
            .waitUntil("it goes for the swimmer", () -> bear.getAttackTarget() == swimmer.entity(), 100)
            .waitUntil("it mauls the swimmer", swimmer::wasHurt, 250)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a sea bear points at a swimmer who steps onto a sand circle and swims off")
    public static void leavesSandCirclesBe(TestContext t) {
        pool(t);
        t.setBlock(5, 0, 0, ModBlocks.SAND_CIRCLE);
        EntitySeaBear bear = bear(t, -4, 1, 0);
        TestPlayer swimmer = swimmer(t, 0, 0);
        t.sequence()
            .waitUntil("it goes for the swimmer", () -> bear.getAttackTarget() == swimmer.entity(), 100)
            .then(
                () -> swimmer.entity()
                    .setPositionAndUpdate(t.x(5), t.y(1), t.z(0)))
            .waitUntil("it points", () -> bear.getAnimation() == EntitySeaBear.ANIMATION_POINT, 200)
            .waitUntil("it lets the swimmer be", () -> bear.getAttackTarget() == null, 40)
            .succeed();
    }

    @GameTest(timeout = 100, description = "a sea bear on dry land flops about")
    public static void flopsOnLand(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntitySeaBear bear = bear(t, 0, 0, 0);
        double startY = bear.posY;
        t.sequence()
            .waitUntil("it bounces", () -> bear.posY > startY + .5, 60)
            .succeed();
    }
}
