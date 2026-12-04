package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import ganymedes01.etfuturum.entities.EntityRabbit;
import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityBunfungus;
import industries.angelic.mobrewind.common.entity.EntityMungus;
import industries.angelic.mobrewind.common.item.ModItems;

/** The bunfungus: it squashes monsters, begs for and eats carrots, guards munguses, and grows out of rabbits. */
public final class MobRewindBunfungusGameTests {

    private MobRewindBunfungusGameTests() {}

    private static EntityBunfungus bunfungus(TestContext t, double x, double z) {
        EntityBunfungus bunfungus = t.spawn(EntityBunfungus::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(bunfungus)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(bunfungus)
                .foreignWrites() == 0);
        return bunfungus;
    }

    private static void watch(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    @GameTest(timeout = 400, description = "a bunfungus goes for a spider and squashes it")
    public static void squashesMonsters(TestContext t) {
        watch(t);
        EntityBunfungus bunfungus = bunfungus(t, -3, 0);
        EntitySpider spider = t.spawnVanilla(EntitySpider::new, 4, 0);
        t.sequence()
            .waitUntil("it goes for the spider", () -> bunfungus.getAttackTarget() == spider, 100)
            .waitUntil("it hurts the spider", () -> spider.getHealth() < spider.getMaxHealth() || spider.isDead, 280)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a bunfungus begs a player holding a carrot, then eats one and grows strong")
    public static void begsForAndEatsCarrots(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -8);
        feeder.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Items.carrot, 4));
        EntityBunfungus bunfungus = bunfungus(t, 0, 4);
        t.sequence()
            .waitUntil("it begs", bunfungus::isBegging, 250)
            .then(() -> t.check(bunfungus.interact(feeder.entity()), "it won't take the carrot"))
            .waitUntil(
                "it eats the carrot",
                () -> bunfungus.isCarroted() && bunfungus.isPotionActive(Potion.damageBoost),
                80)
            .succeed();
    }

    @GameTest(timeout = 200, description = "a mungus hurt by a zombie calls a bunfungus onto it")
    public static void guardsMunguses(TestContext t) {
        watch(t);
        EntityMungus mungus = t.spawn(EntityMungus::new, 0, 0);
        EntityBunfungus bunfungus = bunfungus(t, 5, 0);
        EntityZombie zombie = t.spawnVanilla(EntityZombie::new, -6, 0);
        t.sequence()
            .waitTicks(5)
            .then(() -> mungus.attackEntityFrom(DamageSource.causeMobDamage(zombie), 1))
            .waitUntil("the bunfungus goes for the zombie", () -> bunfungus.getAttackTarget() == zombie, 100)
            .succeed();
    }

    @GameTest(timeout = 200, description = "mungal spores turn an Et Futurum rabbit into a bunfungus, now and then")
    public static void growsOutOfRabbits(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -2);
        feeder.entity()
            .setCurrentItemOrArmor(0, new ItemStack(ModItems.MUNGAL_SPORES, 64));
        EntityRabbit rabbit = t.spawn(EntityRabbit::new, 0, 0);
        EntityBunfungus[] turned = new EntityBunfungus[1];
        t.sequence()
            .waitTicks(5)
            .waitUntil("it turns", () -> {
                if (!rabbit.isDead) feeder.entity()
                    .interactWith(rabbit);
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityBunfungus.class, rabbit.boundingBox.expand(3, 3, 3)))
                    turned[0] = (EntityBunfungus) o;
                return turned[0] != null;
            }, 120)
            .then(() -> {
                t.check(rabbit.isDead, "the rabbit is still there");
                t.check(turned[0].isRabbitForm(), "it isn't growing from the rabbit");
            })
            .succeed();
    }
}
