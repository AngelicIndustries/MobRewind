package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityColossoteus;

/**
 * The colossoteus in a tank like the review aquarium: it breaches at prey on a ledge and bites it, and backs its head
 * out of the bank and itself out of corners.
 */
public final class MobRewindColossoteusGameTests {

    private MobRewindColossoteusGameTests() {}

    /** Its head and jaw, as {@link EntityColossoteus#partsInBlocks} numbers its parts. */
    private static final int FRONT = 1 | 1 << 1;

    /**
     * A glass tank 81 by 65 and 22 deep on the floor, open on top, with a stone ledge 6 wide along its west side at
     * the water's surface, as the review aquarium; a 28-block body needs that room to turn. It clears itself after
     * the test, as the arena's own reset reaches 24 blocks out and 10 up only.
     */
    private static void tank(TestContext t) {
        t.fill(-24, 0, -32, 56, 21, 32, Blocks.glass);
        t.fill(-23, 0, -31, 55, 21, 31, Blocks.water);
        t.fill(-23, 0, -31, -18, 21, 31, Blocks.stone);
        t.onEnd(() -> t.fill(-24, 0, -32, 56, 22, 32, Blocks.air));
        t.player("Watcher", 0, -30)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    private static void runs(TestContext t, EntityColossoteus colossoteus) {
        t.always(
            "its brain runs",
            () -> !t.brain(colossoteus)
                .hasFailed());
    }

    @GameTest(
        timeout = 1700,
        description = "a colossoteus breaches at a villager on a ledge, bites it, and gets its head out of the ledge")
    public static void breachesAtAVillagerOnALedge(TestContext t) {
        tank(t);
        EntityVillager villager = t.spawnAt(EntityVillager::new, -20, 22, 0, true);
        villager.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0);
        // It takes prey within its 40-block follow range only. From 34 blocks off, held from wandering until it has
        // the villager, the breach is what this tests, not whether its wander first brings it in range.
        EntityColossoteus colossoteus = t.spawnAt(EntityColossoteus::new, 10, 6, 0, false);
        t.turnOff(colossoteus, "wander");
        runs(t, colossoteus);
        t.sequence()
            .waitUntil("it takes the villager", () -> colossoteus.getAttackTarget() == villager, 200)
            .then(
                () -> t.brain(colossoteus)
                    .toggleActivity("wander"))
            .waitUntil(
                "the villager is bitten",
                () -> villager.getHealth() < villager.getMaxHealth() || !villager.isEntityAlive(),
                1200)
            .waitUntil(
                "its head is out of the ledge",
                () -> (colossoteus.partsInBlocks(colossoteus.rotationYaw) & FRONT) == 0,
                200)
            .succeed();
    }

    @GameTest(
        timeout = 2700,
        description = "a colossoteus gives up a villager out of its reach behind the shore, and bites one at the edge")
    public static void passesOverPreyOutOfReach(TestContext t) {
        tank(t);
        // The nearer villager stands on a pillar behind the tank, 11 blocks from the water, beyond any breach; the
        // other at the ledge's edge.
        t.fill(-28, 0, 0, -28, 21, 0, Blocks.stone);
        t.onEnd(() -> t.fill(-28, 0, 0, -28, 22, 0, Blocks.air));
        EntityVillager back = t.spawnAt(EntityVillager::new, -28, 22, 0, true);
        EntityVillager edge = t.spawnAt(EntityVillager::new, -18, 22, 26, true);
        for (EntityVillager villager : new EntityVillager[] { back, edge })
            villager.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .setBaseValue(0);
        // Nearer the one at the back, which it takes first.
        EntityColossoteus colossoteus = t.spawnAt(EntityColossoteus::new, -6, 6, 0, false);
        runs(t, colossoteus);
        t.sequence()
            .waitUntil(
                "the villager at the edge is bitten",
                () -> edge.getHealth() < edge.getMaxHealth() || !edge.isEntityAlive(),
                2600)
            .succeed();
    }

    @GameTest(
        timeout = 1200,
        description = "a colossoteus parked with its head in the ledge, as after a breach, backs out and bites the villager on it")
    public static void backsOffTheLedgeAndBites(TestContext t) {
        tank(t);
        EntityVillager villager = t.spawnAt(EntityVillager::new, -20, 22, 0, true);
        villager.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0);
        // Its root 3 blocks off the ledge's face, facing it, as in the review aquarium: its head reaches into the
        // stone.
        EntityColossoteus colossoteus = t.spawnAt(EntityColossoteus::new, -14.5, 16, 0, false);
        colossoteus.rotationYaw = colossoteus.prevRotationYaw = 90;
        // Held still until it has taken the pose it swims in, which reaches further than the one it spawns in.
        noAI(colossoteus, true);
        runs(t, colossoteus);
        t.sequence()
            .waitTicks(3)
            .then(
                () -> t.check(
                    (colossoteus.partsInBlocks(colossoteus.rotationYaw) & FRONT) != 0,
                    "its head doesn't start in the ledge"))
            .then(() -> {
                noAI(colossoteus, false);
                colossoteus.setAttackTarget(villager);
            })
            .waitUntil(
                "its head is out of the ledge",
                () -> (colossoteus.partsInBlocks(colossoteus.rotationYaw) & FRONT) == 0,
                200)
            .waitUntil(
                "the villager is bitten",
                () -> villager.getHealth() < villager.getMaxHealth() || !villager.isEntityAlive(),
                900)
            .succeed();
    }

    /** Its own switch for its AI, kept in its saved data only. */
    private static void noAI(EntityColossoteus colossoteus, boolean off) {
        NBTTagCompound tag = new NBTTagCompound();
        colossoteus.writeEntityToNBT(tag);
        tag.setBoolean("NoAI", off);
        colossoteus.readEntityFromNBT(tag);
    }

    @GameTest(timeout = 700, description = "a colossoteus nosed into a corner of its tank backs out and swims off")
    public static void backsOutOfACorner(TestContext t) {
        tank(t);
        EntityColossoteus colossoteus = t.spawnAt(EntityColossoteus::new, 51, 8, 27, false);
        // Facing the corner, south-east.
        colossoteus.rotationYaw = colossoteus.prevRotationYaw = -45;
        runs(t, colossoteus);
        double startX = colossoteus.posX, startZ = colossoteus.posZ;
        t.sequence()
            .waitUntil("it is 8 blocks out of the corner", () -> {
                double dx = colossoteus.posX - startX, dz = colossoteus.posZ - startZ;
                return dx * dx + dz * dz > 64;
            }, 600)
            .succeed();
    }
}
