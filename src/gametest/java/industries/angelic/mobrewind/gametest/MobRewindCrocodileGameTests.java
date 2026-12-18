package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityCrocodile;

/** The crocodile. */
public final class MobRewindCrocodileGameTests {

    private MobRewindCrocodileGameTests() {}

    @GameTest(timeout = 160, description = "a crocodile on land can lunge again as soon as the last lunge finishes")
    public static void consecutiveLunges(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 2, 0);
        pig.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(80);
        pig.setHealth(80);
        pig.setSneaking(true);
        EntityCrocodile croc = t.spawn(EntityCrocodile::new, 0, 0);
        // Keep the same unmounted prey in range throughout both animations.
        t.always("the prey is free", () -> {
            pig.setPosition(croc.posX + 2, croc.posY, croc.posZ);
            return pig.ridingEntity == null;
        });
        t.sequence()
            .then(() -> croc.setAttackTarget(pig))
            .waitUntil("the first lunge begins", () -> croc.getAnimation() == EntityCrocodile.ANIMATION_LUNGE, 100)
            .waitUntil("the first lunge ends", () -> croc.getAnimation() != EntityCrocodile.ANIMATION_LUNGE, 26)
            .waitUntil("it lunges again", () -> croc.getAnimation() == EntityCrocodile.ANIMATION_LUNGE, 3)
            .succeed();
    }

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
