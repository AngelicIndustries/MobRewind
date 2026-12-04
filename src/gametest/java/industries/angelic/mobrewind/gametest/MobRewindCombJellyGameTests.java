package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityCombJelly;
import industries.angelic.mobrewind.common.item.ItemMobBucket;
import industries.angelic.mobrewind.common.item.ModItems;

/** The comb jelly: it drifts about the water, and a water bucket scoops it up and lets it out as it was. */
public final class MobRewindCombJellyGameTests {

    private MobRewindCombJellyGameTests() {}

    /** A pool nine blocks across and five deep, walled with glass. */
    private static void pool(TestContext t) {
        t.fill(-5, 0, -5, 5, 5, 5, Blocks.glass);
        t.fill(-4, 0, -4, 4, 4, 4, Blocks.water);
        t.fill(-4, 5, -4, 4, 5, 4, Blocks.air);
    }

    private static EntityCombJelly jelly(TestContext t, double x, double y, double z) {
        EntityCombJelly jelly = t.spawnAt(EntityCombJelly::new, x, y, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(jelly)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(jelly)
                .foreignWrites() == 0);
        return jelly;
    }

    @GameTest(timeout = 500, description = "a comb jelly drifts slowly about the pool and stays in the water")
    public static void driftsAbout(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCombJelly jelly = jelly(t, 0, 2, 0);
        // It drifts a few thousandths of a block a tick and changes its mind, so its path is what counts.
        double[] path = { 0, jelly.posX, jelly.posY, jelly.posZ };
        t.always("it stays in the water", () -> {
            double dx = jelly.posX - path[1], dy = jelly.posY - path[2], dz = jelly.posZ - path[3];
            path[0] += Math.sqrt(dx * dx + dy * dy + dz * dz);
            path[1] = jelly.posX;
            path[2] = jelly.posY;
            path[3] = jelly.posZ;
            return jelly.ticksExisted < 20 || jelly.isInWater();
        });
        t.sequence()
            .waitUntil("it drifts a block", () -> path[0] > 1, 450)
            .succeed();
    }

    @GameTest(
        timeout = 100,
        description = "a water bucket scoops up a comb jelly, and its bucket lets it out as it was")
    public static void bucketsAndReleases(TestContext t) {
        pool(t);
        TestPlayer player = t.player("Scooper", 0, -7)
            .gameMode(WorldSettings.GameType.SURVIVAL)
            .undying();
        player.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Items.water_bucket));
        EntityCombJelly jelly = jelly(t, 0, 2, 0);
        NBTTagCompound kind = new NBTTagCompound();
        jelly.writeEntityToNBT(kind);
        kind.setInteger("Variant", 2);
        kind.setFloat("JellyScale", 1.1F);
        jelly.readEntityFromNBT(kind);
        t.sequence()
            .then(() -> {
                t.check(jelly.interact(player.entity()), "the bucket won't take it");
                t.check(jelly.isDead, "it is still in the water");
                ItemStack bucket = player.entity()
                    .getHeldItem();
                t.check(bucket != null && bucket.getItem() == ModItems.COMB_JELLY_BUCKET, "no comb jelly bucket");
                int x = (int) Math.floor(t.x(2)), y = (int) Math.floor(t.y(3)), z = (int) Math.floor(t.z(2));
                t.check(
                    ((ItemMobBucket) ModItems.COMB_JELLY_BUCKET).empty(t.world(), player.entity(), bucket, x, y, z, 1),
                    "the bucket won't empty");
                EntityCombJelly released = null;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(
                        EntityCombJelly.class,
                        net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 1, y - 1, z - 1, x + 2, y + 2, z + 2)))
                    released = (EntityCombJelly) o;
                t.check(released != null, "no jelly came out");
                t.check(
                    released.getVariant() == 2 && Math.abs(released.getJellyScale() - 1.1F) < 1e-4,
                    "it came out as another jelly");
                t.check(released.isFromBucket(), "it doesn't know it came from a bucket");
            })
            .succeed();
    }
}
