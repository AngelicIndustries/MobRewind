package industries.angelic.mobrewind.gametest;

import java.util.Random;

import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.entity.EntityRoadrunner;
import industries.angelic.mobrewind.common.entity.EntityTarantulaHawk;

/** The tarantula hawk: it stings spiders, buries a stung one in sand, lands, comes to its food, flees roadrunners. */
public final class MobRewindTarantulaHawkGameTests {

    private MobRewindTarantulaHawkGameTests() {}

    private static void watcher(TestContext t) {
        t.player("Watcher", 0, -16)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    private static void runs(TestContext t, EntityTarantulaHawk[] hawk) {
        t.always(
            "its brain runs",
            () -> !t.brain(hawk[0])
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(hawk[0])
                .foreignWrites() == 0);
    }

    @GameTest(description = "the first prey check uses modern's reduced 15-tick search interval")
    public static void preyInterval(TestContext t) {
        watcher(t);
        EntitySpider spider = t.spawnVanilla(EntitySpider::new, 6, 0);
        EntityTarantulaHawk hawk = t.spawn(EntityTarantulaHawk::new, -6, 0);
        // Forge packs may replace java.util.Random. Find a draw that distinguishes the two intervals.
        Random rng = hawk.getRNG();
        int seed = 0;
        for (; seed < 10000; seed++) {
            rng.setSeed(seed);
            if (rng.nextInt(8) != 0) continue;
            rng.setSeed(seed);
            if (rng.nextInt(15) != 0) break;
        }
        t.check(seed < 10000, "could not isolate a prey check");
        rng.setSeed(seed);
        // Tick only the brain so unrelated entity updates cannot consume the seeded draws.
        t.brain(hawk)
            .tick();
        t.check(hawk.getAttackTarget() == spider, "missed the first spider check");
        t.sequence()
            .succeed();
    }

    @GameTest(timeout = 500, description = "a tarantula hawk finds a spider by itself and stings it")
    public static void stingsASpider(TestContext t) {
        watcher(t);
        EntitySpider spider = t.spawnVanilla(EntitySpider::new, 6, 0);
        EntityTarantulaHawk[] hawk = { t.spawn(EntityTarantulaHawk::new, -6, 0) };
        runs(t, hawk);
        t.sequence()
            .waitUntil("the spider is stung", () -> spider.isPotionActive(ModEffects.DEBILITATING_STING), 400)
            .succeed();
    }

    @GameTest(
        timeout = 1500,
        description = "a tarantula hawk drags a stung spider to sand and buries it, finding it again after a save and load")
    public static void buriesAStungSpider(TestContext t) {
        t.fill(-12, -1, -12, 12, -1, 12, Blocks.sand);
        watcher(t);
        EntitySpider spider = t.spawnVanilla(EntitySpider::new, 4, 0);
        spider.addPotionEffect(new PotionEffect(ModEffects.DEBILITATING_STING.id, EntityTarantulaHawk.STING_DURATION));
        EntityTarantulaHawk[] hawk = { t.spawn(EntityTarantulaHawk::new, -4, 0) };
        runs(t, hawk);
        t.sequence()
            .then(() -> hawk[0].setAttackTarget(spider))
            .waitUntil("it drags the spider", () -> hawk[0].isDragging(), 400)
            .waitUntil("it digs", () -> hawk[0].isDigging(), 400)
            .waitTicks(20)
            // Dragging, the spider rides it and saves with it; digging, it saves alone and must find it again.
            .then(() -> hawk[0] = Reload.of(t, hawk[0]))
            .waitTicks(5)
            .then(() -> t.check(hawk[0].isDigging(), "it stopped digging after loading"))
            .waitUntil("it is done digging", () -> !hawk[0].isDigging() && !hawk[0].isDragging(), 600)
            .then(() -> t.check(spider.ridingEntity == null, "the spider still rides it"))
            .succeed();
    }

    @GameTest(timeout = 600, description = "a tarantula hawk flying above the ground lands")
    public static void lands(TestContext t) {
        watcher(t);
        EntityTarantulaHawk[] hawk = { t.spawnAt(EntityTarantulaHawk::new, 0, 5, 0, false) };
        hawk[0].setFlying(true);
        runs(t, hawk);
        t.sequence()
            .waitUntil("it is on the ground", () -> !hawk[0].isFlying() && hawk[0].onGround, 500)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a tarantula hawk comes to a player holding a spider eye")
    public static void comesToItsFood(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 7, 0);
        feeder.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Items.spider_eye));
        EntityTarantulaHawk[] hawk = { t.spawn(EntityTarantulaHawk::new, 1, 0) };
        runs(t, hawk);
        t.sequence()
            .waitUntil("it is near the player", () -> feeder.distanceTo(hawk[0]) < 4, 300)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a tarantula hawk flees a roadrunner")
    public static void fleesARoadrunner(TestContext t) {
        watcher(t);
        EntityRoadrunner roadrunner = t.spawn(EntityRoadrunner::new, 3, 0);
        EntityTarantulaHawk[] hawk = { t.spawn(EntityTarantulaHawk::new, -1, 0) };
        runs(t, hawk);
        t.sequence()
            .waitUntil("it is scared", () -> hawk[0].isScared(), 40)
            .waitUntil("it is 12 blocks away", () -> hawk[0].getDistanceToEntity(roadrunner) > 12, 300)
            .succeed();
    }
}
