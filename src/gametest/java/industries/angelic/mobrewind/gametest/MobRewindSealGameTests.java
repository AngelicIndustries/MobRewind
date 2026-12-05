package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntitySeal;

/** The seal: a reward it can't make yet doesn't keep it rooted to the spot waiting for its feeder. */
public final class MobRewindSealGameTests {

    private MobRewindSealGameTests() {}

    @GameTest(
        timeout = 260,
        description = "a seal holding a reward whose item no mod provides goes on with its life instead of waiting rooted")
    public static void pendingRewardsDontRootSeals(TestContext t) {
        t.fill(-6, 0, -6, 6, 2, 6, Blocks.glass);
        t.fill(-5, 0, -5, 5, 1, 5, Blocks.water);
        t.fill(-5, 0, -5, 5, 0, 5, Blocks.dirt);
        TestPlayer feeder = t.player("Feeder", 0, -9);
        EntitySeal seal = t.spawnAt(EntitySeal::new, 0, 1, 0, false);
        t.always(
            "its brain runs",
            () -> !t.brain(seal)
                .hasFailed());
        t.sequence()
            .then(() -> {
                NBTTagCompound tag = new NBTTagCompound();
                seal.writeEntityToNBT(tag);
                tag.setString(
                    "FeederUUID",
                    feeder.entity()
                        .getUniqueID()
                        .toString());
                tag.setString("SealReward", "mobrewind:no_such_reward");
                tag.setInteger("SealRewardCount", 1);
                seal.readEntityFromNBT(tag);
                t.check(
                    !seal.pendingRewardKey()
                        .isEmpty(),
                    "the seal has no pending reward");
                t.check(!seal.hasPendingReward(), "a reward it can't make still keeps it from swimming and hunting");
                t.always(
                    "it never waits rooted on its reward",
                    () -> t.brain(seal)
                        .agent()
                        .runningLeaves()
                        .stream()
                        .noneMatch(leaf -> leaf.endsWith("diveForItems")));
            })
            .waitTicks(240)
            .then(() -> t.check(seal.feederUUID != null, "the seal forgot its feeder"))
            .succeed();
    }

    private static boolean running(TestContext t, EntitySeal seal, String goal) {
        return t.brain(seal)
            .agent()
            .runningLeaves()
            .stream()
            .anyMatch(leaf -> leaf.endsWith(goal));
    }

    @GameTest(timeout = 300, description = "a seal going for a fish lets go of it when it falls in love")
    public static void loveStopsItemHunting(TestContext t) {
        t.fill(-6, 0, -6, 6, 2, 6, Blocks.glass);
        t.fill(-5, 0, -5, 5, 1, 5, Blocks.water);
        t.fill(-5, 0, -5, 5, 0, 5, Blocks.dirt);
        TestPlayer player = t.player("Watcher", 0, -9);
        EntitySeal seal = t.spawnAt(EntitySeal::new, -4, 1, 0, false);
        t.sequence()
            .then(() -> {
                // Far enough that the hunt can't end by itself in the ticks the test allows.
                EntityItem fish = new EntityItem(t.world(), t.x(4), t.y(1.5), t.z(0), new ItemStack(Items.fish));
                fish.delayBeforeCanPickup = 32767;
                t.world()
                    .spawnEntityInWorld(fish);
            })
            // It looks for items on a random chance each goal tick.
            .waitUntil("it goes for the fish", () -> running(t, seal, "targetItems"), 200)
            .then(() -> seal.func_146082_f(player.entity()))
            .waitUntil("it lets the fish go", () -> !running(t, seal, "targetItems"), 6)
            .succeed();
    }
}
