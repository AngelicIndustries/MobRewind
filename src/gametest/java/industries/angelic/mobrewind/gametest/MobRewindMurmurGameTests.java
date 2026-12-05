package industries.angelic.mobrewind.gametest;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityMurmur;
import industries.angelic.mobrewind.common.entity.EntityMurmurHead;

/**
 * The murmur: its body grows its head on its shoulders, one and only one, which strikes out on its neck at a player,
 * bites and draws back, passes hits on to the body at half strength and dies with it; and the body walks after a
 * quarry that is far off.
 */
public final class MobRewindMurmurGameTests {

    private MobRewindMurmurGameTests() {}

    private static EntityMurmur murmur(TestContext t, double x, double z) {
        EntityMurmur murmur = t.spawn(EntityMurmur::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(murmur)
                .hasFailed());
        // The head is a mob of its own with its own brain, which the body only places.
        t.always("its head's brain runs, and nothing but its motor turns it", () -> {
            EntityMurmurHead head = murmur.getHead();
            if (head == null || head.isDead) return true;
            return !t.brain(head)
                .hasFailed()
                && t.brain(head)
                    .foreignWrites() == 0;
        });
        return murmur;
    }

    private static List<?> heads(TestContext t) {
        return t.world()
            .getEntitiesWithinAABB(
                EntityMurmurHead.class,
                AxisAlignedBB.getBoundingBox(t.x(-24), t.y(-2), t.z(-24), t.x(24), t.y(12), t.z(24)));
    }

    private static boolean hasHead(EntityMurmur murmur) {
        EntityMurmurHead head = murmur.getHead();
        return head != null && head.getBody() == murmur;
    }

    @GameTest(timeout = 100, description = "a murmur grows one head, which rests on its shoulders as it walks")
    public static void growsOneHead(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMurmur murmur = murmur(t, 0, 0);
        t.sequence()
            .waitUntil("it has a head", () -> hasHead(murmur), 5)
            .then(() -> t.always("it keeps one head", () -> heads(t).size() == 1))
            .then(() -> t.always("its head rests on its shoulders", () -> {
                EntityMurmurHead head = murmur.getHead();
                Vec3 shoulders = murmur.getNeckBottom(1);
                return head != null && head.isPulledIn()
                    && head.getDistance(shoulders.xCoord, shoulders.yCoord + .55, shoulders.zCoord) < .05;
            }))
            .then(
                () -> t.check(
                    !murmur.getHead()
                        .writeToNBTOptional(new NBTTagCompound()),
                    "its head would be saved"))
            .waitTicks(80)
            .succeed();
    }

    @GameTest(timeout = 60, description = "a murmur that loses its head grows a new one, and only one")
    public static void regrowsALostHead(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMurmur murmur = murmur(t, 0, 0);
        EntityMurmurHead[] first = new EntityMurmurHead[1];
        t.sequence()
            .waitUntil("it has a head", () -> hasHead(murmur), 5)
            .then(() -> {
                first[0] = murmur.getHead();
                first[0].setDead();
            })
            .waitUntil("it grows a new head", () -> hasHead(murmur) && murmur.getHead() != first[0], 5)
            .waitTicks(5)
            .then(() -> t.check(heads(t).size() == 1, heads(t).size() + " heads"))
            .succeed();
    }

    @GameTest(timeout = 400, description = "a murmur's head rises, sweeps at a player, bites and draws back")
    public static void bitesAPlayer(TestContext t) {
        TestPlayer victim = t.player("Victim", 6, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        victim.undying();
        EntityMurmur murmur = murmur(t, -4, 0);
        boolean[] bitten = new boolean[1];
        t.sequence()
            .waitUntil("it has a head", () -> hasHead(murmur), 5)
            .waitUntil(
                "its head rises on its neck",
                () -> !murmur.getHead()
                    .isPulledIn(),
                100)
            .waitUntil(
                "it turns angry",
                () -> murmur.getHead()
                    .isAngry() && murmur.isAngry(),
                100)
            .waitUntil("it bites", () -> {
                bitten[0] |= victim.entity().hurtTime > 0;
                return bitten[0];
            }, 200)
            .waitUntil(
                "it draws back",
                () -> murmur.getHead()
                    .isPulledIn(),
                3)
            .succeed();
    }

    @GameTest(timeout = 40, description = "a hit on a murmur's head hurts its body by half")
    public static void headHitsHurtTheBodyByHalf(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMurmur murmur = murmur(t, 0, 0);
        t.sequence()
            .waitUntil("it has a head", () -> hasHead(murmur), 5)
            .then(() -> {
                EntityMurmurHead head = murmur.getHead();
                t.check(head.attackEntityFrom(DamageSource.generic, 10), "the hit didn't land");
                t.check(Math.abs(murmur.getHealth() - 25) < .01, "the body has " + murmur.getHealth() + " health");
                t.check(Math.abs(head.getHealth() - 30) < .01, "the head has " + head.getHealth() + " health");
            })
            .succeed();
    }

    @GameTest(timeout = 80, description = "a murmur's head dies with its body")
    public static void headDiesWithTheBody(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityMurmur murmur = murmur(t, 0, 0);
        EntityMurmurHead[] head = new EntityMurmurHead[1];
        t.sequence()
            .waitUntil("it has a head", () -> hasHead(murmur), 5)
            .then(() -> {
                head[0] = murmur.getHead();
                murmur.attackEntityFrom(DamageSource.outOfWorld, 100);
            })
            .waitUntil("its head goes", () -> head[0].isDead, 40)
            .then(() -> t.check(heads(t).isEmpty(), "a head is left"))
            .succeed();
    }

    @GameTest(timeout = 500, description = "a murmur walks after a quarry more than 16 blocks off")
    public static void followsAFarQuarry(TestContext t) {
        TestPlayer victim = t.player("Victim", 12, 12)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        victim.undying();
        EntityMurmur murmur = murmur(t, -8, -8);
        double start = murmur.getDistanceToEntity(victim.entity());
        t.sequence()
            .waitUntil("its body walks closer", () -> murmur.getDistanceToEntity(victim.entity()) < start - 6, 450)
            .succeed();
    }
}
