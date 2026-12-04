package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.potion.Potion;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityCaveCentipede;
import industries.angelic.mobrewind.common.entity.EntityCockroach;

/** The cave centipede: it hunts players and cockroaches and poisons what it bites. */
public final class MobRewindCaveCentipedeGameTests {

    private MobRewindCaveCentipedeGameTests() {}

    private static void runs(TestContext t, EntityCaveCentipede centipede) {
        t.always(
            "its brain runs",
            () -> !t.brain(centipede)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(centipede)
                .foreignWrites() == 0);
    }

    @GameTest(timeout = 400, description = "a cave centipede goes for a player nearby and bites, poisoning them")
    public static void bitesAPlayer(TestContext t) {
        TestPlayer player = t.player("Player", 6, 0)
            .undying();
        EntityCaveCentipede centipede = t.spawn(EntityCaveCentipede::new, -4, 0);
        runs(t, centipede);
        t.sequence()
            .waitUntil(
                "the player is bitten and poisoned",
                () -> player.wasHurt() && player.entity()
                    .isPotionActive(Potion.poison),
                350)
            .succeed();
    }

    @GameTest(timeout = 500, description = "a cave centipede hunts a cockroach")
    public static void huntsACockroach(TestContext t) {
        t.player("Watcher", 0, -16)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCockroach cockroach = t.spawn(EntityCockroach::new, 6, 0);
        // Held still: a cockroach outruns a centipede, and the test is about the hunt.
        cockroach.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0);
        EntityCaveCentipede centipede = t.spawn(EntityCaveCentipede::new, -4, 0);
        runs(t, centipede);
        t.sequence()
            .waitUntil(
                "the cockroach is hurt",
                () -> cockroach.getHealth() < cockroach.getMaxHealth() || !cockroach.isEntityAlive(),
                450)
            .succeed();
    }
}
