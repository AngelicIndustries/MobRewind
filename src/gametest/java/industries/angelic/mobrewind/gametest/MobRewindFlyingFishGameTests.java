package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityFlyingFish;

/** The flying fish: hurt, or now and then on its own, it leaps from the water and glides. */
public final class MobRewindFlyingFishGameTests {

    private MobRewindFlyingFishGameTests() {}

    @GameTest(timeout = 300, description = "a flying fish hurt by a player leaps from the water and glides")
    public static void leapsWhenHurt(TestContext t) {
        t.fill(-8, 0, -8, 8, 5, 8, Blocks.glass);
        t.fill(-7, 0, -7, 7, 4, 7, Blocks.water);
        t.fill(-7, 5, -7, 7, 5, 7, Blocks.air);
        TestPlayer player = t.player("Angler", 0, -10)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityFlyingFish fish = t.spawnAt(EntityFlyingFish::new, 0, 1, 0, false);
        t.always(
            "its brain runs",
            () -> !t.brain(fish)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(fish)
                .foreignWrites() == 0);
        double surface = t.y(5);
        t.always(
            "the upward leap starts near the surface",
            () -> !fish.isGliding() || fish.motionY <= 0 || fish.prevPosY >= surface - .5);
        t.sequence()
            .waitTicks(5)
            .then(() -> fish.attackEntityFrom(DamageSource.causePlayerDamage(player.entity()), 1))
            .waitUntil("it glides above the water", () -> fish.isGliding() && fish.posY > surface, 250)
            .succeed();
    }

    @GameTest(
        timeout = 700,
        description = "a flying fish left alone makes for the surface now and then and leaps to glide")
    public static void leapsOnItsOwn(TestContext t) {
        t.fill(-8, 0, -8, 8, 5, 8, Blocks.glass);
        t.fill(-7, 0, -7, 7, 4, 7, Blocks.water);
        t.fill(-7, 5, -7, 7, 5, 7, Blocks.air);
        t.player("Watcher", 0, -10)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityFlyingFish fish = t.spawnAt(EntityFlyingFish::new, 0, 1, 0, false);
        t.always(
            "its brain runs",
            () -> !t.brain(fish)
                .hasFailed());
        double surface = t.y(5);
        t.sequence()
            .waitUntil(
                "it clears the surface by a body height",
                () -> fish.isGliding() && fish.posY > surface + fish.height,
                650)
            .succeed();
    }
}
