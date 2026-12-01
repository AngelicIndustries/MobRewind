package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityCrocodile;

/** The crocodile. */
public final class MobRewindCrocodileGameTests {

    private MobRewindCrocodileGameTests() {}

    @GameTest(timeout = 400, description = "a crocodile goes for a pig and bites it")
    public static void bitesAPig(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 5, 0);
        EntityCrocodile crocodile = t.spawn(EntityCrocodile::new, -4, 0);
        t.always(
            "its brain runs",
            () -> !t.brain(crocodile)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(crocodile)
                .foreignWrites() == 0);
        t.sequence()
            .then(() -> crocodile.setAttackTarget(pig))
            .waitUntil("the pig is hurt", () -> pig.getHealth() < pig.getMaxHealth() || !pig.isEntityAlive(), 300)
            .succeed();
    }
}
