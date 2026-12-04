package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityFroststalker;
import industries.angelic.mobrewind.common.entity.EntityIceShard;
import industries.angelic.mobrewind.common.item.ModItems;

/** The froststalker: it hunts, sheds ice shards when hurt, regrows its spikes in water and follows helmet wearers. */
public final class MobRewindFroststalkerGameTests {

    private MobRewindFroststalkerGameTests() {}

    private static EntityFroststalker stalker(TestContext t, double x, double z) {
        EntityFroststalker stalker = t.spawn(EntityFroststalker::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(stalker)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(stalker)
                .foreignWrites() == 0);
        return stalker;
    }

    @GameTest(timeout = 500, description = "a froststalker circles a pig, then leaps on it or bites it")
    public static void huntsAPig(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 4, 0);
        EntityFroststalker stalker = stalker(t, -3, 0);
        t.turnOff(stalker, "wander");
        t.sequence()
            .then(() -> stalker.setAttackTarget(pig))
            .waitUntil("the pig is hurt", () -> pig.getHealth() < pig.getMaxHealth() || !pig.isEntityAlive(), 450)
            .succeed();
    }

    @GameTest(timeout = 200, description = "a spiked froststalker hit by a player shakes ice shards off")
    public static void shakesIceShardsWhenHit(TestContext t) {
        TestPlayer player = t.player("Attacker", 0, -2)
            .undying();
        EntityFroststalker stalker = stalker(t, 0, 0);
        t.turnOff(stalker, "wander");
        t.turnOff(stalker, "players");
        t.turnOff(stalker, "hurtBy");
        t.sequence()
            .waitTicks(5)
            .then(() -> player.attack(stalker))
            .waitUntil("it shakes its spikes", stalker::isSpikeShaking, 10)
            .waitUntil(
                "ice shards fly",
                () -> !t.world()
                    .getEntitiesWithinAABB(EntityIceShard.class, stalker.boundingBox.expand(4, 4, 4))
                    .isEmpty(),
                40)
            .succeed();
    }

    @GameTest(timeout = 700, description = "a froststalker without spikes grows them back in water")
    public static void regrowsSpikesInWater(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.fill(-3, 0, -3, 3, 2, 3, Blocks.glass);
        t.fill(-2, 0, -2, 2, 1, 2, Blocks.water);
        t.fill(-2, 2, -2, 2, 2, 2, Blocks.air);
        EntityFroststalker stalker = t.spawnAt(EntityFroststalker::new, 0, 0, 0, false);
        t.turnOff(stalker, "leaveWater");
        t.sequence()
            .then(() -> {
                NBTTagCompound tag = new NBTTagCompound();
                stalker.writeEntityToNBT(tag);
                tag.setBoolean("Spiked", false);
                stalker.readEntityFromNBT(tag);
                t.check(!stalker.hasSpikes(), "it kept its spikes");
            })
            // It checks every 200 ticks, and only counts while it is in the water at that moment.
            .waitUntil("its spikes grow back", stalker::hasSpikes, 650)
            .succeed();
    }

    @GameTest(
        timeout = 600,
        description = "a froststalker follows a player in a froststalker helmet and leaves them be")
    public static void followsAHelmetWearer(TestContext t) {
        TestPlayer leader = t.player("Leader", 0, -12)
            .undying();
        leader.entity()
            .setCurrentItemOrArmor(4, new ItemStack(ModItems.FROSTSTALKER_HELMET));
        EntityFroststalker stalker = stalker(t, 0, 0);
        t.turnOff(stalker, "wander");
        t.always("it never goes for its leader", () -> stalker.getAttackTarget() != leader.entity());
        t.sequence()
            .waitUntil("it comes after them", () -> stalker.getDistanceToEntity(leader.entity()) < 7, 550)
            .succeed();
    }
}
