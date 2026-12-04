package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.entity.EntityTriops;

/** The triops: fed carrots, a pair breeds and lays eggs on the water, which hatch into young that grow up. */
public final class MobRewindTriopsGameTests {

    private MobRewindTriopsGameTests() {}

    /** A pool nine blocks across and three deep, walled with glass. */
    private static void pool(TestContext t) {
        t.fill(-5, 0, -5, 5, 3, 5, Blocks.glass);
        t.fill(-4, 0, -4, 4, 2, 4, Blocks.water);
        t.fill(-4, 3, -4, 4, 3, 4, Blocks.air);
    }

    private static EntityTriops triops(TestContext t, double x, double z) {
        EntityTriops triops = t.spawnAt(EntityTriops::new, x, 0, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(triops)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(triops)
                .foreignWrites() == 0);
        return triops;
    }

    private static boolean eggsOnPool(TestContext t) {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) if (t.world()
            .getBlock((int) Math.floor(t.x(x)), (int) Math.floor(t.y(3)), (int) Math.floor(t.z(z)))
            == ModBlocks.TRIOPS_EGGS) return true;
        return false;
    }

    @GameTest(timeout = 900, description = "two triops fed carrots breed and lay eggs on the water")
    public static void breedAndLayEggs(TestContext t) {
        pool(t);
        TestPlayer feeder = t.player("Feeder", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityTriops first = triops(t, -2, 0), second = triops(t, 2, 0);
        t.sequence()
            .then(() -> {
                for (EntityTriops triops : new EntityTriops[] { first, second }) {
                    feeder.entity()
                        .setCurrentItemOrArmor(0, new ItemStack(Items.carrot));
                    t.check(triops.interact(feeder.entity()), "it won't take the carrot");
                }
            })
            .waitUntil("they lay eggs on the water", () -> eggsOnPool(t), 850)
            .succeed();
    }

    @GameTest(timeout = 60, description = "triops eggs hatch into young triops")
    public static void eggsHatch(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        int x = (int) Math.floor(t.x(0)), y = (int) Math.floor(t.y(3)), z = (int) Math.floor(t.z(0));
        t.sequence()
            .then(() -> {
                t.world()
                    .setBlock(x, y, z, ModBlocks.TRIOPS_EGGS);
                ModBlocks.TRIOPS_EGGS.updateTick(t.world(), x, y, z, t.world().rand);
                t.check(
                    t.world()
                        .isAirBlock(x, y, z),
                    "the eggs are still there");
                int young = 0;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(
                        EntityTriops.class,
                        net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 2, y - 3, z - 2, x + 3, y + 2, z + 3)))
                    if (((EntityTriops) o).isChild()) young++;
                t.check(young >= 2, "only " + young + " young hatched");
            })
            .succeed();
    }

    @GameTest(timeout = 100, description = "a young triops grows up")
    public static void youngGrowUp(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -7)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityTriops young = triops(t, 0, 0);
        NBTTagCompound tag = new NBTTagCompound();
        young.writeEntityToNBT(tag);
        tag.setInteger("BabyAge", -20);
        young.readEntityFromNBT(tag);
        t.sequence()
            .then(() -> t.check(young.isChild(), "it isn't young"))
            .waitUntil("it grows up", () -> !young.isChild(), 60)
            .succeed();
    }
}
