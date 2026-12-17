package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityTusklin;

/** The tusklin: it charges players, brown mushrooms pacify it, and saddled it carries a rider until it bucks them. */
public final class MobRewindTusklinGameTests {

    private MobRewindTusklinGameTests() {}

    private static EntityTusklin tusklin(TestContext t, double x, double z) {
        EntityTusklin tusklin = t.spawn(EntityTusklin::new, x, z);
        t.turnOff(tusklin, "wander");
        t.always(
            "its brain runs",
            () -> !t.brain(tusklin)
                .hasFailed());
        t.always(
            "nothing but its motor and its rider turn it",
            () -> t.brain(tusklin)
                .foreignWrites() == 0);
        return tusklin;
    }

    @GameTest(description = "a buck carries the rider forward with the moving tusklin")
    public static void throwMomentum(TestContext t) {
        EntityTusklin tusklin = tusklin(t, 0, 0);
        TestPlayer rider = t.player("Rider", 0, -2)
            .undying();
        tusklin.setSaddled(true);
        rider.ride(tusklin);
        tusklin.setAnimation(EntityTusklin.ANIMATION_BUCK);
        tusklin.setAnimationTick(5);
        tusklin.onUpdate();
        rider.entity().motionX = -.7;
        tusklin.motionX = .2;
        tusklin.onUpdate();
        EntityPlayerMP victim = rider.entity();
        double yaw = Math.toRadians(tusklin.rotationYaw);
        t.check(victim.ridingEntity == null && Math.abs(victim.motionY - .9) < .001, "no buck");
        t.check(
            Math.abs(victim.motionX - tusklin.motionX + Math.sin(yaw) * .9) < .001
                && Math.abs(victim.motionZ - tusklin.motionZ - Math.cos(yaw) * .9) < .001,
            "buck lost mount velocity");
        t.sequence()
            .succeed();
    }

    @GameTest(timeout = 500, description = "a tusklin charges and gores a player")
    public static void goresPlayers(TestContext t) {
        TestPlayer player = t.player("Victim", 0, -5)
            .undying();
        tusklin(t, 0, 4);
        t.sequence()
            .waitUntil("it gores the player", player::wasHurt, 450)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a tusklin given a brown mushroom leaves its feeder alone")
    public static void brownMushroomsPacifyIt(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -4)
            .undying();
        EntityTusklin tusklin = tusklin(t, 0, 2);
        t.sequence()
            .then(() -> {
                feeder.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Blocks.brown_mushroom));
                t.check(tusklin.interact(feeder.entity()), "it won't take the mushroom");
                t.check(tusklin.getPassiveTicks() > 0, "it isn't pacified");
                feeder.entity()
                    .setCurrentItemOrArmor(0, null);
                tusklin.setAttackTarget(null);
                t.always("it never goes for its feeder", () -> tusklin.getAttackTarget() != feeder.entity());
            })
            .waitTicks(350)
            .succeed();
    }

    @GameTest(timeout = 300, description = "a saddled tusklin charges ahead under its rider, then bucks them off")
    public static void carriesThenBucksItsRider(TestContext t) {
        TestPlayer rider = t.player("Rider", 0, -3)
            .undying();
        EntityTusklin tusklin = tusklin(t, 0, 0);
        double[] start = new double[2];
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                rider.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.saddle));
                t.check(tusklin.interact(rider.entity()), "it won't take the saddle");
                t.check(tusklin.isSaddled(), "it isn't saddled");
                rider.entity()
                    .setCurrentItemOrArmor(0, null);
                rider.ride(tusklin);
                start[0] = tusklin.posX;
                start[1] = tusklin.posZ;
            })
            .waitUntil("it carries its rider", () -> rider.entity().ridingEntity == tusklin, 10)
            .waitUntil("it bucks its rider off", () -> rider.entity().ridingEntity == null, 120)
            .then(() -> {
                double dx = tusklin.posX - start[0], dz = tusklin.posZ - start[1];
                t.check(dx * dx + dz * dz > 9, "it didn't charge ahead");
            })
            .succeed();
    }
}
