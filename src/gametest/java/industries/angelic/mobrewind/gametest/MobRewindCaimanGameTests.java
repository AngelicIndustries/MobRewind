package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.block.BlockReptileEgg;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.entity.EntityCaiman;

/** The caiman: it snatches small animals, bellows in the water, and hatches tamed to a player nearby. */
public final class MobRewindCaimanGameTests {

    private MobRewindCaimanGameTests() {}

    private static EntityCaiman caiman(TestContext t, double x, double y, double z) {
        EntityCaiman caiman = t.spawnAt(EntityCaiman::new, x, y, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(caiman)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(caiman)
                .foreignWrites() == 0);
        return caiman;
    }

    @GameTest(timeout = 500, description = "a caiman goes for a chicken, grabs it in its jaws and bites it")
    public static void snatchesAChicken(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityChicken chicken = t.spawnVanilla(EntityChicken::new, 4, 0);
        EntityCaiman caiman = caiman(t, -2, 0, 0);
        t.turnOff(caiman, "stroll");
        boolean[] held = new boolean[1];
        t.always("(noting whether it grabs)", () -> {
            held[0] |= caiman.getHeldMobId() == chicken.getEntityId();
            return true;
        });
        t.sequence()
            // Its own search for prey rolls one in 180 each time it looks.
            .then(() -> caiman.setAttackTarget(chicken))
            .waitUntil(
                "the chicken is bitten",
                () -> chicken.getHealth() < chicken.getMaxHealth() || !chicken.isEntityAlive(),
                450)
            .then(() -> t.check(held[0], "it bit without grabbing"))
            .succeed();
    }

    @GameTest(timeout = 300, description = "a caiman off its bellow cooldown floats up in the water and bellows")
    public static void bellowsInTheWater(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.fill(-6, 0, -6, 6, 4, 6, Blocks.glass);
        t.fill(-5, 0, -5, 5, 3, 5, Blocks.water);
        t.fill(-5, 4, -5, 5, 4, 5, Blocks.air);
        EntityCaiman caiman = caiman(t, 0, 1, 0);
        t.sequence()
            .then(() -> {
                NBTTagCompound tag = new NBTTagCompound();
                caiman.writeEntityToNBT(tag);
                tag.setInteger("BellowCooldown", 0);
                caiman.readEntityFromNBT(tag);
            })
            .waitUntil("it bellows", caiman::isBellowing, 250)
            .succeed();
    }

    @GameTest(timeout = 100, description = "caiman eggs on sand hatch into caimans tamed to the player nearby")
    public static void hatchesTamedToANearbyPlayer(TestContext t) {
        TestPlayer keeper = t.player("Keeper", 0, -3);
        t.sequence()
            .then(() -> {
                int x = (int) Math.floor(t.x(0)), y = (int) t.y(0), z = (int) Math.floor(t.z(0));
                t.world()
                    .setBlock(x, y - 1, z, Blocks.sand);
                t.world()
                    .setBlock(x, y, z, ModBlocks.CAIMAN_EGG, BlockReptileEgg.metadata(2, 2), 3);
                for (int i = 0; i < 500 && t.world()
                    .getBlock(x, y, z) == ModBlocks.CAIMAN_EGG; i++)
                    ModBlocks.CAIMAN_EGG.updateTick(t.world(), x, y, z, t.world().rand);
                t.check(
                    t.world()
                        .isAirBlock(x, y, z),
                    "the eggs never hatched");
                int tamed = 0;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(
                        EntityCaiman.class,
                        net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 2, y - 1, z - 2, x + 3, y + 2, z + 3))) {
                    EntityCaiman baby = (EntityCaiman) o;
                    if (baby.isChild() && baby.func_152114_e(keeper.entity())) tamed++;
                }
                t.check(tamed == 2, "hatched " + tamed + " tamed babies, not 2");
            })
            .succeed();
    }
}
