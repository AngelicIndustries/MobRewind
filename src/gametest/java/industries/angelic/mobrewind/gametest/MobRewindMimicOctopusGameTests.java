package industries.angelic.mobrewind.gametest;

import net.minecraft.block.Block;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityMimicOctopus;
import industries.angelic.mobrewind.common.entity.EntityMimicOctopus.MimicState;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The mimic octopus: lobster tails tame it, it takes on the colour of what it rests on, flees players in camouflage,
 * copies what its owner shows it, learns to fight from mimicream, scares off its owner's foes as a creeper on land, and
 * dries out on land unless it holds a water bucket.
 */
public final class MobRewindMimicOctopusGameTests {

    private MobRewindMimicOctopusGameTests() {}

    /** A sand-floored pool seventeen blocks across and three deep, walled with glass. */
    private static void pool(TestContext t) {
        t.fill(-9, 0, -9, 9, 3, 9, Blocks.glass);
        t.fill(-8, 0, -8, 8, 0, 8, Blocks.sand);
        t.fill(-8, 1, -8, 8, 2, 8, Blocks.water);
        t.fill(-8, 3, -8, 8, 3, 8, Blocks.air);
    }

    private static EntityMimicOctopus octopus(TestContext t, double x, double y, double z) {
        EntityMimicOctopus octopus = t.spawnAt(EntityMimicOctopus::new, x, y, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(octopus)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(octopus)
                .foreignWrites() == 0);
        return octopus;
    }

    private static boolean give(TestPlayer player, EntityMimicOctopus octopus, ItemStack stack) {
        player.entity()
            .setCurrentItemOrArmor(0, stack);
        return octopus.interact(player.entity());
    }

    private static void tame(TestContext t, TestPlayer owner, EntityMimicOctopus octopus) {
        for (int i = 0; i < 9 && !octopus.isTamed(); i++) give(owner, octopus, new ItemStack(ModItems.LOBSTER_TAIL));
        t.check(octopus.isTamed(), "nine lobster tails didn't tame it");
        owner.entity()
            .setCurrentItemOrArmor(0, null);
    }

    @GameTest(timeout = 40, description = "lobster tails tame a mimic octopus, and it then follows its owner")
    public static void lobsterTailsTame(TestContext t) {
        pool(t);
        TestPlayer owner = t.player("Owner", 0, -11)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMimicOctopus octopus = octopus(t, 0, 1, 0);
        t.sequence()
            .then(() -> {
                tame(t, owner, octopus);
                t.check(octopus.shouldFollow(), "a newly tamed octopus doesn't follow");
            })
            .succeed();
    }

    @GameTest(timeout = 40, description = "an octopus let change again takes on the colour of the sand under it")
    public static void camouflagesOnSand(TestContext t) {
        pool(t);
        TestPlayer owner = t.player("Owner", 0, -11)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMimicOctopus octopus = octopus(t, 0, 1, 0);
        t.sequence()
            .then(() -> {
                tame(t, owner, octopus);
                give(owner, octopus, new ItemStack(Items.dye, 1, 0));
                t.check(octopus.isStopChange(), "an ink sac didn't stop its changing");
                give(owner, octopus, new ItemStack(Items.dye, 1, 0));
                t.check(!octopus.isStopChange(), "a second ink sac didn't let it change again");
                t.check(
                    octopus.getMimickedBlock() >> 4 == Block.getIdFromBlock(Blocks.sand),
                    "it mimics block " + (octopus.getMimickedBlock() >> 4) + ", not the sand");
                t.check(octopus.isActiveCamo(), "it isn't camouflaged");
            })
            .succeed();
    }

    @GameTest(timeout = 200, description = "a wild octopus flees a player in survival, camouflaged")
    public static void fleesPlayersInCamouflage(TestContext t) {
        pool(t);
        TestPlayer player = t.player("Diver", 0, -11)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        player.undying();
        EntityMimicOctopus octopus = octopus(t, 0, 1, -6);
        t.sequence()
            .waitUntil("it camouflages", octopus::isActiveCamo, 150)
            .succeed();
    }

    @GameTest(timeout = 40, description = "shown gunpowder, a tame octopus turns into a creeper")
    public static void copiesWhatItIsShown(TestContext t) {
        pool(t);
        TestPlayer owner = t.player("Owner", 0, -11)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMimicOctopus octopus = octopus(t, 0, 1, 0);
        t.sequence()
            .then(() -> {
                tame(t, owner, octopus);
                give(owner, octopus, new ItemStack(Items.gunpowder));
                t.check(octopus.getMimicState() == MimicState.CREEPER, "it is " + octopus.getMimicState());
            })
            .succeed();
    }

    @GameTest(
        timeout = 40,
        description = "mimicream upgrades a tame octopus to mimicube colours, and a bucket keeps it")
    public static void mimicreamUpgrades(TestContext t) {
        pool(t);
        TestPlayer owner = t.player("Owner", 0, -11)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMimicOctopus octopus = octopus(t, 0, 1, 0);
        t.sequence()
            .then(() -> {
                tame(t, owner, octopus);
                EntityMimicOctopus bucketed = new EntityMimicOctopus(t.world());
                bucketed.loadFromBucket(octopus.saveToBucket());
                t.check(!bucketed.isUpgraded(), "a bucket alone upgraded it");
                t.check(bucketed.isTamed(), "it came out of the bucket wild");
                for (int i = 0; i < 6 && !octopus.isUpgraded(); i++)
                    give(owner, octopus, new ItemStack(ModItems.MIMICREAM));
                t.check(octopus.isUpgraded(), "six mimicreams didn't upgrade it");
                t.check(octopus.getMimicState() == MimicState.MIMICUBE, "it is " + octopus.getMimicState());
                bucketed = new EntityMimicOctopus(t.world());
                bucketed.loadFromBucket(octopus.saveToBucket());
                t.check(bucketed.isUpgraded(), "it lost its upgrade in the bucket");
            })
            .succeed();
    }

    @GameTest(timeout = 300, description = "a tame octopus closes on its target on land and turns into a creeper")
    public static void scaresFoesAsACreeper(TestContext t) {
        t.player("Owner", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMimicOctopus octopus = octopus(t, 0, 0, 0);
        EntityZombie zombie = t.spawnVanilla(EntityZombie::new, 5, 0);
        t.sequence()
            .then(() -> {
                octopus.setTamed(true);
                octopus.setAttackTarget(zombie);
            })
            .waitUntil("it turns into a creeper", () -> octopus.getMimicState() == MimicState.CREEPER, 250)
            .succeed();
    }

    @GameTest(timeout = 60, description = "on land an octopus dries out, unless it holds a water bucket")
    public static void driesOutOnLand(TestContext t) {
        t.player("Owner", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMimicOctopus dry = octopus(t, -2, 0, 0), wet = octopus(t, 2, 0, 0);
        t.sequence()
            .then(() -> wet.setCurrentItemOrArmor(0, new ItemStack(Items.water_bucket)))
            .waitTicks(20)
            .then(() -> {
                t.check(dry.getMoistness() < 60000, "it stays moist on land");
                t.check(wet.getMoistness() == 60000, "a water bucket didn't keep it moist");
            })
            .succeed();
    }
}
