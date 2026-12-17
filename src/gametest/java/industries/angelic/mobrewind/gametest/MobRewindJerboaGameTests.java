package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.entity.EntityJerboa;
import industries.angelic.mobrewind.common.item.ModItems;

/** The jerboa: it hops about, is befriended with insects, begs for seeds and gives Fleet Footed. */
public final class MobRewindJerboaGameTests {

    private MobRewindJerboaGameTests() {}

    private static EntityJerboa jerboa(TestContext t, double x, double z) {
        EntityJerboa jerboa = t.spawn(EntityJerboa::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(jerboa)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(jerboa)
                .foreignWrites() == 0);
        return jerboa;
    }

    @GameTest(timeout = 300, description = "a jerboa gets about in hops at night")
    public static void getsAboutInHops(TestContext t) {
        // The runner freezes time at noon. A daytime nap can last the rest of the test.
        long time = t.world()
            .getWorldTime();
        t.world()
            .setWorldTime(19000);
        t.onEnd(
            () -> t.world()
                .setWorldTime(time));
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityJerboa jerboa = jerboa(t, 0, 0);
        double startX = jerboa.posX, startZ = jerboa.posZ;
        boolean[] hopped = new boolean[1];
        t.always("tracking", () -> {
            hopped[0] |= !jerboa.onGround && jerboa.motionY > 0;
            return true;
        });
        t.sequence()
            .waitUntil("it hops 3 blocks off", () -> {
                double dx = jerboa.posX - startX, dz = jerboa.posZ - startZ;
                return hopped[0] && dx * dx + dz * dz > 9;
            }, 280)
            .succeed();
    }

    @GameTest(timeout = 100, description = "a jerboa given a maggot is befriended and stays")
    public static void befriendedWithInsects(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -2);
        EntityJerboa jerboa = jerboa(t, 0, 0);
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                t.check(!jerboa.isBefriended(), "it starts befriended");
                feeder.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(ModItems.MAGGOT));
                t.check(jerboa.interact(feeder.entity()), "it won't take the maggot");
                t.check(jerboa.isBefriended(), "it isn't befriended");
            })
            .succeed();
    }

    @GameTest(timeout = 400, description = "a befriended jerboa begs for seeds and fed them gives Fleet Footed")
    public static void begsForSeeds(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -6);
        feeder.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Items.wheat_seeds, 64));
        EntityJerboa jerboa = jerboa(t, 0, 2);
        jerboa.setBefriended(true);
        t.sequence()
            .waitUntil("it begs", jerboa::isBegging, 250)
            .waitUntil("its feeder gets Fleet Footed", () -> {
                jerboa.interact(feeder.entity());
                return feeder.entity()
                    .isPotionActive(ModEffects.FLEET_FOOTED);
            }, 100)
            .succeed();
    }

    @GameTest(timeout = 100, description = "Fleet Footed speeds a sprint-jump and lets go after landing")
    public static void fleetFootedSpeedsSprintJumps(TestContext t) {
        TestPlayer runner = t.player("Runner", 0, 0);
        double base = runner.entity()
            .getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue();
        t.sequence()
            .then(() -> {
                runner.entity()
                    .addPotionEffect(new PotionEffect(ModEffects.FLEET_FOOTED.id, 200));
                runner.sprint(true);
                runner.entity().motionY = .42;
                runner.entity().onGround = false;
            })
            .waitUntil(
                "it speeds the jump",
                () -> runner.entity()
                    .getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue() > base + .1,
                20)
            .then(() -> runner.sprint(false))
            .waitUntil(
                "it lets go after landing",
                () -> runner.entity()
                    .getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue() < base + .1,
                60)
            .succeed();
    }
}
