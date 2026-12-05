package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntitySeagull;

/**
 * The seagull: it steals food from a player's hotbar, takes food lying about and eats it later, drops what it holds
 * when hurt, flies off from players next to it and comes down to land after a while aloft.
 */
public final class MobRewindSeagullGameTests {

    private MobRewindSeagullGameTests() {}

    private static EntitySeagull seagull(TestContext t, double x, double z) {
        EntitySeagull seagull = t.spawn(EntitySeagull::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(seagull)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(seagull)
                .foreignWrites() == 0);
        return seagull;
    }

    /** Ready to steal at once, as a seagull that hasn't stolen or eaten for a while is. */
    private static void hungry(EntitySeagull seagull) {
        NBTTagCompound tag = new NBTTagCompound();
        seagull.writeEntityToNBT(tag);
        tag.setInteger("StealCooldown", 0);
        seagull.readEntityFromNBT(tag);
    }

    private static void watcher(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    @GameTest(timeout = 400, description = "a seagull swoops on a player in survival and steals food from their hotbar")
    public static void stealsFromPlayers(TestContext t) {
        TestPlayer victim = t.player("Victim", 6, 0)
            .undying();
        victim.entity().inventory.setInventorySlotContents(4, new ItemStack(Items.bread, 3));
        EntitySeagull seagull = seagull(t, -2, 0);
        hungry(seagull);
        t.sequence()
            .waitUntil("it steals the bread", () -> seagull.getHeldItem() != null, 350)
            .then(() -> {
                t.check(
                    seagull.getHeldItem()
                        .getItem() == Items.bread,
                    "it holds something else");
                ItemStack left = victim.entity().inventory.getStackInSlot(4);
                t.check(left != null && left.stackSize == 2, "it didn't take one bread from the hotbar");
            })
            .succeed();
    }

    @GameTest(timeout = 600, description = "a seagull takes bread lying about and eats it later, healing")
    public static void eatsWhatItTakes(TestContext t) {
        watcher(t);
        EntitySeagull seagull = seagull(t, -6, 0);
        seagull.setHealth(4);
        EntityItem bread = new EntityItem(t.world(), t.x(6), t.y(0), t.z(0), new ItemStack(Items.bread));
        t.world()
            .spawnEntityInWorld(bread);
        t.onEnd(bread::setDead);
        t.sequence()
            .waitUntil("it takes the bread", () -> seagull.getHeldItem() != null, 250)
            .waitUntil("it eats the bread", () -> seagull.getHeldItem() == null, 260)
            .then(() -> t.check(seagull.getHealth() > 4, "eating didn't heal it"))
            .succeed();
    }

    @GameTest(timeout = 60, description = "a seagull drops what it holds when hurt")
    public static void dropsItsFoodWhenHurt(TestContext t) {
        watcher(t);
        EntitySeagull seagull = seagull(t, 0, 0);
        seagull.setCurrentItemOrArmor(0, new ItemStack(Items.cooked_fished));
        t.sequence()
            .then(() -> seagull.attackEntityFrom(DamageSource.generic, 1))
            .then(() -> {
                t.check(seagull.getHeldItem() == null, "it still holds the fish");
                t.check(
                    !t.world()
                        .getEntitiesWithinAABB(EntityItem.class, seagull.boundingBox.expand(2, 2, 2))
                        .isEmpty(),
                    "the fish isn't on the ground");
            })
            .succeed();
    }

    @GameTest(timeout = 300, description = "a seagull flies up and away from a player in survival right beside it")
    public static void scattersFromPlayers(TestContext t) {
        EntitySeagull seagull = seagull(t, 0, 0);
        // It only notices a player within two blocks, so it mustn't walk off before one comes.
        t.turnOff(seagull, "wander");
        double startY = seagull.posY;
        t.sequence()
            .waitTicks(20)
            .then(
                () -> t.player("Walker", 0, 1.5)
                    .undying())
            .waitUntil("it takes off", seagull::isFlying, 100)
            .waitUntil("it climbs", () -> seagull.posY > startY + 2, 60)
            .succeed();
    }

    @GameTest(timeout = 6100, description = "a seagull aloft comes down to land after a while")
    public static void landsAfterAWhileAloft(TestContext t) {
        watcher(t);
        EntitySeagull seagull = t.spawnAt(EntitySeagull::new, 0, 8, 0, false);
        t.always(
            "its brain runs",
            () -> !t.brain(seagull)
                .hasFailed());
        seagull.setFlying(true);
        t.sequence()
            // Alex's Mobs' seagulls soar a long while: a circle can follow a circle straight away. Most land within
            // 1700 ticks; some take over 2300.
            .waitUntil("it lands", () -> !seagull.isFlying() && seagull.onGround, 6000)
            .succeed();
    }
}
