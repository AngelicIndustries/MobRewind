package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityAnaconda;
import industries.angelic.mobrewind.common.entity.EntityAnacondaPart;

/** The anaconda: its body trails behind it, it coils round and squeezes its prey, and meals make it shed. */
public final class MobRewindAnacondaGameTests {

    private MobRewindAnacondaGameTests() {}

    private static EntityAnaconda anaconda(TestContext t, double x, double z) {
        EntityAnaconda anaconda = t.spawn(EntityAnaconda::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(anaconda)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(anaconda)
                .foreignWrites() == 0);
        return anaconda;
    }

    @GameTest(timeout = 300, description = "an anaconda's seven segments trail behind its head as it goes")
    public static void bodyTrailsBehind(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 5, 0)
            .undying();
        feeder.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Items.chicken));
        EntityAnaconda anaconda = anaconda(t, -4, 0);
        t.sequence()
            .waitUntil("it slithers toward the chicken", () -> anaconda.posX > t.x(-1), 250)
            .then(() -> {
                EntityAnacondaPart[] parts = anaconda.getSegments();
                for (int i = 0; i < parts.length; i++) {
                    double ahead = i == 0 ? anaconda.posX : parts[i - 1].posX;
                    t.check(parts[i].posX < ahead, "segment " + i + " isn't behind the one before it");
                    t.check(
                        parts[i].getDistanceToEntity(i == 0 ? anaconda : parts[i - 1]) < 1.6,
                        "segment " + i + " came loose");
                }
            })
            .succeed();
    }

    @GameTest(timeout = 400, description = "an anaconda bites a pig, coils round it and squeezes it")
    public static void coilsRoundItsPrey(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 3, 0);
        // Keep the six-block approach, but keep the pig from wandering out of the arena before the bite.
        pig.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0);
        pig.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(32);
        pig.setHealth(32);
        int[] bite = new int[1];
        EntityAnaconda anaconda = anaconda(t, -3, 0);
        t.turnOff(anaconda, "wander");
        t.sequence()
            .then(() -> anaconda.setAttackTarget(pig))
            .waitUntil("it coils round the pig", anaconda::isStrangling, 250)
            .then(() -> {
                bite[0] = anaconda.ticksExisted;
                t.check(pig.getHealth() == 28, "expected a four-point bite");
            })
            .waitUntil("it squeezes the pig", () -> pig.getHealth() < 28, 45)
            .then(() -> {
                int elapsed = anaconda.ticksExisted - bite[0];
                t.check(elapsed == 40, "first squeeze after " + elapsed + " ticks");
                t.check(pig.getHealth() == 20, "expected one quarter of maximum health");
            })
            .waitUntil("it squeezes again", () -> pig.getHealth() < 20, 25)
            .then(() -> {
                int elapsed = anaconda.ticksExisted - bite[0];
                t.check(elapsed == 60, "second squeeze after " + elapsed + " ticks");
                t.check(pig.getHealth() == 12, "expected another quarter of maximum health");
            })
            .succeed();
    }

    @GameTest(timeout = 600, description = "an anaconda's third meal works down its body and sets it shedding")
    public static void shedsAfterItsThirdMeal(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityChicken chicken = t.spawnVanilla(EntityChicken::new, 2, 0);
        EntityAnaconda anaconda = anaconda(t, -2, 0);
        t.turnOff(anaconda, "wander");
        t.sequence()
            .then(() -> {
                NBTTagCompound tag = new NBTTagCompound();
                anaconda.writeEntityToNBT(tag);
                tag.setInteger("Feedings", 2);
                anaconda.readEntityFromNBT(tag);
                anaconda.setAttackTarget(chicken);
            })
            .waitUntil("it kills the chicken", () -> !chicken.isEntityAlive(), 300)
            .waitUntil("a bulge works down its body", () -> anaconda.swell(3, 0) > 0, 100)
            .waitUntil("it sheds", anaconda::isShedding, 160)
            .succeed();
    }
}
