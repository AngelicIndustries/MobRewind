package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityCapuchinMonkey;

/** The capuchin monkey. */
public final class MobRewindCapuchinGameTests {

    private MobRewindCapuchinGameTests() {}

    @GameTest(timeout = 400, description = "a capuchin monkey goes for its target and scratches it")
    public static void scratchesItsTarget(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 5, 0);
        EntityCapuchinMonkey monkey = t.spawn(EntityCapuchinMonkey::new, -4, 0);
        t.always(
            "its brain runs",
            () -> !t.brain(monkey)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(monkey)
                .foreignWrites() == 0);
        t.sequence()
            .then(() -> monkey.setAttackTarget(pig))
            .waitUntil("the pig is hurt", () -> pig.getHealth() < pig.getMaxHealth() || !pig.isEntityAlive(), 300)
            .succeed();
    }
}
