package industries.angelic.mobrewind.gametest;

import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.api.boat.BoatRegistry;
import industries.angelic.mobrewind.common.entity.EntityHammerheadShark;
import industries.angelic.mobrewind.common.entity.EntityOrca;

/** Sharks and orcas follow a boat a player rows past them. */
public final class MobRewindBoatGameTests {

    private MobRewindBoatGameTests() {}

    /**
     * A sea 3 deep across the arena and a boat at its west end with a player rowing it east, the follower beside it.
     * Once the boat has gone 15 blocks, the follower must be within 12 of it, where one left behind would be 15 off.
     */
    private static <E extends EntityLiving> void follows(TestContext t, Function<World, E> follower, String... others) {
        t.fill(-22, -3, -22, 22, -1, 22, Blocks.water);
        Entity boat = boat(t, -18, 0);
        TestPlayer rower = t.player("Rower", -18, 0)
            .undying()
            .ride(boat);
        E mob = t.spawnAt(follower, -16, -3, 3, false);
        // Its other swimming goals steer its navigation too, wherever they will; off, so only following moves it.
        for (String other : others) t.turnOff(mob, other);
        t.always(
            "its brain runs",
            () -> !t.brain(mob)
                .hasFailed());
        double startX = boat.posX;
        // A rowed boat moves as its rider's client moves it, so the test moves it, an easy 3 blocks a second east,
        // while
        // the rower holds forward, which is what boat followers watch for; an orca swims no faster than 5.
        t.always("rowing east", () -> {
            rower.steer(1, -90);
            boat.motionX = .15;
            boat.setPosition(boat.posX + .15, boat.posY, boat.posZ);
            // A test player isn't carried by what it rides; it sits where the boat is.
            rower.entity()
                .setPosition(boat.posX, boat.posY + boat.getMountedYOffset(), boat.posZ);
            return true;
        });
        t.sequence()
            .waitUntil("the boat has gone 15 blocks", () -> boat.posX - startX > 15, 300)
            .then(() -> t.check(mob.getDistanceToEntity(boat) < 12, "it fell behind: " + mob.getDistanceToEntity(boat)))
            .succeed();
    }

    /** A boat on the water there: vanilla's, or the one a mod such as Et Futurum puts in its place as it joins. */
    private static Entity boat(TestContext t, double dx, double dz) {
        EntityBoat vanilla = new EntityBoat(t.world(), t.x(dx), t.y(-.4), t.z(dz));
        Entity boat = vanilla;
        if (!t.world()
            .spawnEntityInWorld(vanilla) || !vanilla.addedToChunk) {
            boat = null;
            for (Object o : t.world()
                .getEntitiesWithinAABB(Entity.class, vanilla.boundingBox.expand(1.5, 1.5, 1.5)))
                if (o != vanilla && BoatRegistry.isBoat((Entity) o)) boat = (Entity) o;
            t.check(boat != null, "no boat joined the world");
        }
        t.onEnd(boat::setDead);
        return boat;
    }

    @GameTest(timeout = 400, description = "a hammerhead shark follows a boat rowed past it")
    public static void sharkFollowsABoat(TestContext t) {
        follows(t, EntityHammerheadShark::new, "swim");
    }

    @GameTest(timeout = 400, description = "an orca follows a boat rowed past it")
    public static void orcaFollowsABoat(TestContext t) {
        follows(t, EntityOrca::new, "swim", "jump");
    }
}
