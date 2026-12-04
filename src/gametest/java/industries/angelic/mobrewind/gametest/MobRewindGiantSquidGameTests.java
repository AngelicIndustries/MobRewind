package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityCachalotWhale;
import industries.angelic.mobrewind.common.entity.EntityCatfish;
import industries.angelic.mobrewind.common.entity.EntityGiantSquid;

/**
 * The giant squid: it swims mantle first with its tentacles trailing, hunts small fish, struggles in a whale's jaws,
 * pales in shallow water, and lightning makes a blue one of a squid.
 */
public final class MobRewindGiantSquidGameTests {

    private MobRewindGiantSquidGameTests() {}

    /** A pool seventeen blocks across and eight deep, walled with glass, as deep as the arena allows. */
    private static void pool(TestContext t) {
        t.fill(-9, 0, -9, 9, 9, 9, Blocks.glass);
        t.fill(-8, 0, -8, 8, 8, 8, Blocks.water);
        t.fill(-8, 9, -8, 8, 9, 8, Blocks.air);
    }

    private static EntityGiantSquid squid(TestContext t, double x, double y, double z) {
        EntityGiantSquid squid = t.spawnAt(EntityGiantSquid::new, x, y, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(squid)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(squid)
                .foreignWrites() == 0);
        return squid;
    }

    /** How far the part is ahead of the squid along the way it swims. */
    private static double ahead(EntityGiantSquid squid, Entity part) {
        double yaw = Math.toRadians(squid.rotationYaw);
        return (part.posX - squid.posX) * -Math.sin(yaw) + (part.posZ - squid.posZ) * Math.cos(yaw);
    }

    @GameTest(timeout = 300, description = "a giant squid swims mantle first, its tentacles trailing behind")
    public static void swimsMantleFirst(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -11)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityGiantSquid squid = squid(t, 0, 3, 0);
        Entity[] parts = squid.getParts();
        t.sequence()
            .waitTicks(100)
            .then(() -> {
                t.check(ahead(squid, parts[2]) > 1.5, "its mantle tip is " + ahead(squid, parts[2]) + " ahead");
                t.check(ahead(squid, parts[4]) < -1, "its tentacles are " + ahead(squid, parts[4]) + " ahead");
            })
            .succeed();
    }

    @GameTest(timeout = 900, description = "a giant squid hunts a catfish, grabs it and kills it")
    public static void huntsSmallFish(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -11)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityGiantSquid squid = squid(t, -4, 3, 0);
        EntityCatfish catfish = t.spawnAt(EntityCatfish::new, 4, 1, 0, false);
        boolean[] grabbed = new boolean[1];
        t.always("tracking", () -> {
            grabbed[0] |= squid.isGrabbing();
            return true;
        });
        t.sequence()
            .waitUntil("the catfish dies", () -> !catfish.isEntityAlive(), 850)
            .then(() -> t.check(grabbed[0], "it killed the catfish without grabbing it"))
            .succeed();
    }

    @GameTest(timeout = 40, description = "a giant squid caught by a cachalot struggles in its jaws and tears free")
    public static void struggleFreeOfWhales(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -11)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityGiantSquid squid = squid(t, 0, 3, 0);
        t.sequence()
            .then(() -> {
                EntityCachalotWhale whale = new EntityCachalotWhale(t.world());
                whale.setLocationAndAngles(t.x(0), t.y(3), t.z(0), 0, 0);
                boolean caught = false, free = false;
                for (int i = 0; i < 2000 && !free; i++) {
                    free = squid.tickCaptured(whale);
                    caught |= squid.isCaptured();
                }
                t.check(caught, "the whale never held it");
                t.check(free, "it never tore free");
                t.check(!squid.isCaptured(), "it is still held after tearing free");
            })
            .succeed();
    }

    @GameTest(timeout = 100, description = "a giant squid pales in water too shallow for it")
    public static void palesInShallowWater(TestContext t) {
        t.fill(-9, 0, -9, 9, 3, 9, Blocks.glass);
        t.fill(-8, 0, -8, 8, 2, 8, Blocks.water);
        t.fill(-8, 3, -8, 8, 3, 8, Blocks.air);
        t.player("Watcher", 0, -11)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityGiantSquid squid = squid(t, 0, 0, 0);
        t.sequence()
            .waitUntil("it pales", () -> squid.getDepressurization() > .3F, 60)
            .succeed();
    }

    @GameTest(timeout = 40, description = "lightning turns a squid into a blue giant squid")
    public static void lightningMakesABlueGiantSquid(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -11)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntitySquid squid = t.spawnAt(EntitySquid::new, 0, 3, 0, true);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(t.x(-9), t.y(-1), t.z(-9), t.x(9), t.y(10), t.z(9));
        t.onEnd(
            () -> {
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityGiantSquid.class, box)) ((EntityGiantSquid) o).setDead();
            });
        t.sequence()
            .then(() -> {
                boolean canceled = MinecraftForge.EVENT_BUS.post(
                    new EntityStruckByLightningEvent(
                        squid,
                        new EntityLightningBolt(t.world(), squid.posX, squid.posY, squid.posZ)));
                t.check(canceled, "the strike went on to hurt the squid");
            })
            .waitTicks(2)
            .then(() -> {
                t.check(squid.isDead, "the squid is still there");
                boolean blue = false;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityGiantSquid.class, box)) blue |= ((EntityGiantSquid) o).isBlue();
                t.check(blue, "no blue giant squid appeared");
            })
            .succeed();
    }
}
