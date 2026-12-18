package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityBlueJay;
import industries.angelic.mobrewind.common.entity.EntityRaccoon;

/**
 * The blue jay: it scatters from players nearby, flies to food on the ground, sings for seeds, follows whoever feeds it
 * melon and rides the raccoon that player feeds next, and circles and pecks what hurts it.
 */
public final class MobRewindBlueJayGameTests {

    private MobRewindBlueJayGameTests() {}

    private static EntityBlueJay jay(TestContext t, double x, double z) {
        EntityBlueJay jay = t.spawn(EntityBlueJay::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(jay)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(jay)
                .foreignWrites() == 0);
        return jay;
    }

    private static void watcher(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    @GameTest(timeout = 300, description = "a blue jay flies up and away from a player in survival who comes near")
    public static void scattersFromPlayers(TestContext t) {
        EntityBlueJay jay = jay(t, 0, 0);
        // An idle hop can leave scatter range, and an idle flight can pass both checks on its own.
        t.turnOff(jay, "idle");
        double startY = jay.posY;
        t.sequence()
            .waitTicks(20)
            .then(() -> {
                t.check(!jay.isFlying(), "the jay took off before the player arrived");
                t.player("Walker", 0, 3)
                    .undying();
            })
            .waitUntil("it takes off", jay::isFlying, 160)
            .waitUntil("it climbs", () -> jay.posY > startY + 2, 100)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a blue jay flies to bread lying out of reach and eats it")
    public static void eatsFoodOnTheGround(TestContext t) {
        watcher(t);
        EntityBlueJay jay = jay(t, -6, 0);
        jay.setHealth(5);
        EntityItem bread = new EntityItem(t.world(), t.x(6), t.y(0), t.z(0), new ItemStack(Items.bread));
        t.world()
            .spawnEntityInWorld(bread);
        t.onEnd(bread::setDead);
        t.sequence()
            .waitUntil("it eats the bread", () -> bread.isDead, 350)
            .then(() -> t.check(jay.getHealth() > 5, "eating didn't heal it"))
            .succeed();
    }

    @GameTest(
        timeout = 200,
        description = "a blue jay fed seeds sings, and its song shows monsters blue after it stops")
    public static void singsForSeeds(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, 2)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityBlueJay jay = jay(t, 0, 0);
        t.sequence()
            .then(() -> {
                feeder.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.wheat_seeds));
                t.check(jay.interact(feeder.entity()), "it won't take the seeds");
                t.check(jay.getSingTime() > 0, "it doesn't sing");
            })
            .waitUntil("it shows monsters blue", jay::isMakingMonstersBlue, 5)
            .waitUntil("its song ends", () -> jay.getSingTime() == 0, 60)
            .waitTicks(20)
            .then(() -> t.check(jay.isMakingMonstersBlue(), "monsters stop showing blue when its song ends"))
            .succeed();
    }

    @GameTest(
        timeout = 600,
        description = "a blue jay fed melon follows its feeder and joins the raccoon they feed melon")
    public static void teamsUpWithARaccoon(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, 0)
            .undying();
        EntityBlueJay jay = jay(t, 2, 0);
        EntityRaccoon raccoon = t.spawn(EntityRaccoon::new, -8, 0);
        t.sequence()
            .then(() -> {
                feeder.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.melon, 4));
                t.check(jay.interact(feeder.entity()), "it won't take the melon");
                t.check(jay.getFeedTime() > 0, "it isn't following its feeder");
            })
            .then(() -> feeder.walkTo(t.x(8), t.z(0)))
            .waitTicks(100)
            .then(() -> t.check(jay.getDistanceToEntity(feeder.entity()) < 8, "it doesn't follow its feeder"))
            .then(() -> feeder.walkTo(raccoon))
            .waitUntil("its feeder reaches the raccoon", () -> feeder.distanceTo(raccoon) < 3, 200)
            .then(() -> {
                feeder.stop();
                t.check(raccoon.interact(feeder.entity()), "the raccoon won't take the melon");
                t.check(raccoon.isOnSameTeam(jay), "the raccoon isn't on its side");
                // Melon still in hand would keep tempting it, as in Alex's Mobs.
                feeder.entity()
                    .setCurrentItemOrArmor(0, null);
            })
            .waitUntil("it rides the raccoon", () -> jay.ridingEntity == raccoon, 300)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a blue jay hurt by a pig circles it and pecks it")
    public static void pecksWhatHurtsIt(TestContext t) {
        watcher(t);
        EntityBlueJay jay = jay(t, 0, 0);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 4, 0);
        float health = pig.getHealth();
        t.sequence()
            .then(() -> jay.attackEntityFrom(DamageSource.causeMobDamage(pig), 1))
            .waitUntil("it goes for the pig", () -> jay.getAttackTarget() == pig, 20)
            .waitUntil("it pecks the pig", () -> pig.getHealth() < health, 300)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a blue jay hurt by a player doesn't turn on them")
    public static void neverFightsPlayers(TestContext t) {
        TestPlayer hitter = t.player("Hitter", 3, 0)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityBlueJay jay = jay(t, 0, 0);
        t.sequence()
            .then(() -> jay.attackEntityFrom(DamageSource.causeMobDamage(hitter.entity()), 1))
            .waitTicks(40)
            .then(() -> t.check(jay.getAttackTarget() == null, "it fights back"))
            .succeed();
    }

    @GameTest(timeout = 1200, description = "a blue jay aloft comes down to land after a while")
    public static void landsAfterAWhileAloft(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityBlueJay jay = t.spawnAt(EntityBlueJay::new, 0, 8, 0, false);
        t.always(
            "its brain runs",
            () -> !t.brain(jay)
                .hasFailed());
        jay.setFlying(true);
        t.sequence()
            .waitUntil("it lands", () -> !jay.isFlying() && jay.onGround, 1100)
            .succeed();
    }
}
