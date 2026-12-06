package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityLobster;

/** The lobster: it walks the bottom of the water, and up the steps of it. */
public final class MobRewindLobsterGameTests {

    private MobRewindLobsterGameTests() {}

    @GameTest(
        timeout = 700,
        description = "lobsters in a pond's deep middle hop up its one-block step onto the shelf, never pressing it for long")
    public static void climbsPondStep(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.fill(-7, -4, -7, 7, -4, 7, Blocks.stone);
        t.fill(-5, -1, -5, 5, -1, 5, Blocks.water);
        t.fill(-2, -2, -2, 2, -2, 2, Blocks.water);
        EntityLobster[] lobsters = new EntityLobster[3];
        for (int i = 0; i < lobsters.length; i++) lobsters[i] = t.spawn(EntityLobster::new, i - 1, 0);
        int[] pressing = new int[lobsters.length];
        t.always("no lobster presses a step for three seconds", () -> {
            for (int i = 0; i < lobsters.length; i++) {
                EntityLobster lobster = lobsters[i];
                boolean stalled = Math.hypot(lobster.posX - lobster.prevPosX, lobster.posZ - lobster.prevPosZ) < .02;
                pressing[i] = lobster.isCollidedHorizontally && lobster.moveForward > 0 && stalled ? pressing[i] + 1
                    : 0;
                if (pressing[i] > 60) return false;
            }
            return true;
        });
        boolean[] shelf = new boolean[1];
        t.always("watching for the shelf", () -> {
            for (EntityLobster lobster : lobsters)
                if (lobster.onGround && Math.abs(lobster.posY - t.y(-1)) < .05) shelf[0] = true;
            return true;
        });
        t.sequence()
            .waitTicks(600)
            .then(() -> t.check(shelf[0], "no lobster got up onto the shelf"))
            .succeed();
    }
}
