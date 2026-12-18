package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;

import cpw.mods.fml.relauncher.ReflectionHelper;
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

    @GameTest(description = "the saddle rises with a buck, dips in a fling and follows the walking gait")
    public static void saddleMotion(TestContext t) {
        EntityTusklin tusklin = tusklin(t, 0, 0);
        TestPlayer rider = t.player("Rider", 0, -2);
        tusklin.setSaddled(true);
        rider.ride(tusklin);
        tusklin.setAnimation(EntityTusklin.ANIMATION_BUCK);
        checkSeat(t, tusklin, rider, 0, 0);
        checkSeat(t, tusklin, rider, 4, .64);
        checkSeat(t, tusklin, rider, 5, .64);
        checkSeat(t, tusklin, rider, 6, .48);
        checkSeat(t, tusklin, rider, 10, 0);
        tusklin.setAnimation(EntityTusklin.ANIMATION_FLING);
        checkSeat(t, tusklin, rider, 3, -.3);
        checkSeat(t, tusklin, rider, 6, 0);
        tusklin.limbSwing = (float) (Math.PI / 1.4);
        tusklin.limbSwingAmount = .5F;
        checkSeat(t, tusklin, rider, 6, .05);
        t.sequence()
            .succeed();
    }

    private static void checkSeat(TestContext t, EntityTusklin tusklin, TestPlayer rider, int tick, double offset) {
        tusklin.setAnimationTick(tick);
        tusklin.updateRiderPosition();
        double actual = rider.entity().boundingBox.minY - tusklin.posY - (tusklin.height - .3 - .35);
        t.check(Math.abs(actual - offset) < .001, "seat at frame " + tick + " expected " + offset + " got " + actual);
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
        // This is the position the server sent to the player and expects them to acknowledge.
        double sentY = ReflectionHelper
            .getPrivateValue(NetHandlerPlayServer.class, victim.playerNetServerHandler, "lastPosY");
        t.check(Math.abs(victim.posY - tusklin.posY - tusklin.getEyeHeight() - 1) < .001, "wrong launch height");
        t.check(Math.abs(sentY - victim.posY) < .001, "sent dismount Y " + sentY + " but launched from " + victim.posY);
        t.check(
            Math.abs(victim.motionX - tusklin.motionX + Math.sin(yaw) * .9) < .001
                && Math.abs(victim.motionZ - tusklin.motionZ - Math.cos(yaw) * .9) < .001,
            "buck lost mount velocity");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "a delayed buck cannot pull a player off a different mount")
    public static void changesMountBeforeBuck(TestContext t) {
        EntityTusklin tusklin = tusklin(t, 0, 0);
        TestPlayer rider = t.player("Rider", 0, -2);
        tusklin.setSaddled(true);
        rider.ride(tusklin);
        tusklin.setAnimation(EntityTusklin.ANIMATION_BUCK);
        tusklin.setAnimationTick(5);
        tusklin.onUpdate();
        EntityTusklin other = tusklin(t, 4, 0);
        other.setSaddled(true);
        rider.ride(other);
        other.updateRiderPosition();
        EntityPlayerMP player = rider.entity();
        double x = player.posX, y = player.posY, z = player.posZ;
        tusklin.onUpdate();
        t.check(
            player.ridingEntity == other && player.getDistanceSq(x, y, z) < .001 && player.motionY == 0,
            "stale buck moved the new mount's rider");
        t.sequence()
            .succeed();
    }

    @GameTest(timeout = 1400, description = "a tusklin charges and gores a player")
    public static void goresPlayers(TestContext t) {
        TestPlayer player = t.player("Victim", 0, -5)
            .undying();
        EntityTusklin tusklin = tusklin(t, 0, 4);
        t.sequence()
            .waitUntil("it chooses the player", () -> tusklin.getAttackTarget() == player.entity(), 1200)
            .waitUntil("it gores the player", player::wasHurt, 150)
            .succeed();
    }

    @GameTest(timeout = 1600, description = "a brown mushroom pacifies a charging tusklin")
    public static void brownMushroomsPacifyIt(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -4)
            .undying();
        EntityTusklin tusklin = tusklin(t, 0, 0);
        t.sequence()
            .waitUntil("it targets its feeder", () -> tusklin.getAttackTarget() == feeder.entity(), 1200)
            .then(() -> {
                feeder.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Blocks.brown_mushroom));
                t.check(tusklin.interact(feeder.entity()), "it won't take the mushroom");
                t.check(tusklin.getPassiveTicks() > 0, "it isn't pacified");
                t.check(
                    feeder.entity()
                        .getHeldItem() == null,
                    "the mushroom was not consumed");
            })
            .waitUntil("it abandons the charge", () -> tusklin.getAttackTarget() == null, 3)
            .then(() -> t.always("the feeder stays safe", () -> !feeder.wasHurt() && tusklin.getAttackTarget() == null))
            .waitTicks(350)
            .succeed();
    }

    @GameTest(timeout = 1400, description = "a fed tusklin stays peaceful after reloading and a minute of play")
    public static void lastingPacification(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -3)
            .undying();
        EntityTusklin original = t.spawn(EntityTusklin::new, 0, 0);
        feeder.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Blocks.brown_mushroom));
        t.check(original.interact(feeder.entity()), "it refused the mushroom");
        EntityTusklin loaded = Reload.of(t, original);
        t.turnOff(loaded, "wander");
        t.check(loaded.getPassiveTicks() == 1200, "the saved pacification value was lost");
        t.always("no unprovoked attacks", () -> loaded.getAttackTarget() == null && !feeder.wasHurt());
        t.sequence()
            .waitTicks(1250)
            .then(
                () -> t.check(
                    loaded.getPassiveTicks() == 1200 && !loaded.angryAt(feeder.entity()),
                    "pacification expired"))
            .succeed();
    }

    @GameTest(description = "showing a brown mushroom stops a pending fling without consuming it")
    public static void showMushroom(TestContext t) {
        TestPlayer player = t.player("Visitor", 0, 2);
        EntityTusklin tusklin = tusklin(t, 0, 0);
        tusklin.setAttackTarget(player.entity());
        tusklin.setAnimation(EntityTusklin.ANIMATION_FLING);
        tusklin.setAnimationTick(6);
        ItemStack mushroom = new ItemStack(Blocks.brown_mushroom);
        player.entity()
            .setCurrentItemOrArmor(0, mushroom);
        tusklin.onUpdate();
        t.check(tusklin.getAttackTarget() == null && !player.wasHurt(), "it still gored the mushroom holder");
        t.check(
            player.entity()
                .getHeldItem() == mushroom && tusklin.getPassiveTicks() == 0,
            "showing counted as feeding");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "a tusklin fights back against its attacker even with a brown mushroom")
    public static void mushroomDoesNotBlockRevenge(TestContext t) {
        TestPlayer attacker = t.player("Attacker", 0, 2)
            .undying();
        EntityTusklin tusklin = tusklin(t, 0, 0);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                attacker.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Blocks.brown_mushroom, 2));
                t.check(tusklin.interact(attacker.entity()), "it refused the first mushroom");
                attacker.attack(tusklin);
            })
            .waitUntil("it retaliates", attacker::wasHurt, 60)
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
