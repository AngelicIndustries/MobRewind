package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityWarpedToad;

/** The warped toad. */
public final class MobRewindWarpedToadGameTests {

    private MobRewindWarpedToadGameTests() {}

    @GameTest(timeout = 400, description = "a warped toad hops after its prey and hits it with its tongue")
    public static void tonguesItsPrey(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 6, 0);
        EntityWarpedToad toad = t.spawn(EntityWarpedToad::new, -3, 0);
        t.always(
            "its brain runs",
            () -> !t.brain(toad)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(toad)
                .foreignWrites() == 0);
        t.sequence()
            .then(() -> toad.setAttackTarget(pig))
            .waitUntil("the pig is hurt", () -> pig.getHealth() < pig.getMaxHealth() || !pig.isEntityAlive(), 300)
            .succeed();
    }
}
