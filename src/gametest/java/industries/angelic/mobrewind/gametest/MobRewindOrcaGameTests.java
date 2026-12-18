package industries.angelic.mobrewind.gametest;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.entity.EntityCachalotWhale;
import industries.angelic.mobrewind.common.entity.EntityMoose;
import industries.angelic.mobrewind.common.entity.EntityOrca;

/** The orca: it hunts, breaches at prey on the bank, hops back off the shore, breathes and swims with swimmers. */
public final class MobRewindOrcaGameTests {

    private MobRewindOrcaGameTests() {}

    /** A sea 3 deep, flush with the floor, west of x = 3; a superflat world's floor is only 3 blocks thick. */
    private static void sea(TestContext t) {
        t.fill(-20, -3, -10, 2, -1, 10, Blocks.water);
    }

    private static void watcher(TestContext t) {
        t.player("Watcher", 10, -16)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    private static void runs(TestContext t, EntityOrca orca) {
        t.always(
            "its brain runs",
            () -> !t.brain(orca)
                .hasFailed());
        t.always(
            "nothing but its motor and its shore hops turn it",
            () -> t.brain(orca)
                .foreignWrites() == 0);
    }

    @GameTest(
        timeout = 320,
        description = "an orca hunts cachalot calves separately from ordinary prey and ignores adults")
    public static void huntsCachalotCalves(TestContext t) {
        sea(t);
        watcher(t);
        EntityCachalotWhale adult = t.spawnAt(EntityCachalotWhale::new, -7, -3, -5, false);
        EntityCachalotWhale calf = t.spawnAt(EntityCachalotWhale::new, -4, -3, 5, false);
        calf.setGrowingAge(-24000);
        EntityOrca orca = t.spawnAt(EntityOrca::new, -16, -3, 0, false);
        orca.getRNG()
            .setSeed(5);
        runs(t, orca);
        t.turnOff(orca, "prey");
        t.always("the adult is not prey", () -> orca.getAttackTarget() != adult);
        t.sequence()
            .waitUntil("it chooses the calf", () -> orca.getAttackTarget() == calf, 300)
            .succeed();
    }

    @GameTest(description = "an orca truncates fractional jump damage before applying it")
    public static void jumpDamage(TestContext t) {
        EntityOrca orca = t.spawn(EntityOrca::new, 0, 0);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 2, 0);
        orca.getEntityAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(3.75);
        float before = pig.getHealth();
        orca.onJumpHit(pig);
        t.check(before - pig.getHealth() == 3, "jump damage was " + (before - pig.getHealth()));
        t.sequence()
            .succeed();
    }

    @GameTest(description = "an accepted orca hit triggers the victim's thorns")
    public static void jumpTriggersThorns(TestContext t) {
        EntityOrca orca = t.spawn(EntityOrca::new, 0, 0);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 2, 0);
        orca.getEntityAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(3.75);
        equipThorns(pig);
        float before = orca.getHealth();
        orca.onJumpHit(pig);
        t.check(pig.isEntityAlive() && pig.getHealth() < pig.getMaxHealth(), "expected a nonfatal jump hit");
        t.check(orca.getHealth() < before, "thorns did not retaliate");
        // Damage immunity rejects another identical hit. Allow the orca itself to take damage again.
        orca.hurtResistantTime = 0;
        float after = orca.getHealth();
        orca.onJumpHit(pig);
        t.check(orca.getHealth() == after, "a rejected hit triggered thorns");
        t.sequence()
            .succeed();
    }

    private static void equipThorns(EntityPig pig) {
        ItemStack chest = new ItemStack(Items.diamond_chestplate);
        // Above the chance threshold to make retaliation deterministic.
        chest.addEnchantment(Enchantment.thorns, 7);
        pig.setCurrentItemOrArmor(3, chest);
    }

    @GameTest(description = "an orca takes thorns damage on both animated hit frames")
    public static void animatedThorns(TestContext t) {
        EntityOrca orca = t.spawn(EntityOrca::new, 0, 0);
        orca.getEntityAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(3.75);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 0, 3);
        equipThorns(pig);
        orca.setAttackTarget(pig);
        for (int tick : new int[] { 4, 6 }) {
            orca.hurtResistantTime = pig.hurtResistantTime = 0;
            orca.setAnimation(tick == 4 ? EntityOrca.ANIMATION_BITE : EntityOrca.ANIMATION_TAILSWING);
            orca.setAnimationTick(tick);
            float before = orca.getHealth();
            orca.onUpdate();
            t.check(orca.getHealth() < before, "no thorns retaliation on hit frame " + tick);
        }
        t.sequence()
            .succeed();
    }

    @GameTest(timeout = 500, description = "an orca hunting a moose wading in the sea attacks it")
    public static void huntsAMoose(TestContext t) {
        sea(t);
        watcher(t);
        EntityMoose moose = t.spawnAt(EntityMoose::new, -4, -3, 0, false);
        EntityOrca orca = t.spawnAt(EntityOrca::new, -15, -3, 0, false);
        runs(t, orca);
        t.sequence()
            // Alex's Mobs' orca finds prey one check in 200; this test is about the hunt.
            .then(() -> orca.setAttackTarget(moose))
            .waitUntil(
                "the moose is hurt",
                () -> moose.getHealth() < moose.getMaxHealth() || !moose.isEntityAlive(),
                400)
            .succeed();
    }

    @GameTest(timeout = 700, description = "an orca beached on the shore, facing inland, hops back into the sea")
    public static void hopsBackToTheSea(TestContext t) {
        sea(t);
        watcher(t);
        EntityOrca orca = t.spawn(EntityOrca::new, 6, 0);
        orca.rotationYaw = orca.prevRotationYaw = -90;
        runs(t, orca);
        t.sequence()
            .waitUntil("it is in the sea", orca::isInWater, 600)
            .succeed();
    }

    @GameTest(timeout = 400, description = "an orca short of air at the bottom of the sea surfaces and breathes")
    public static void surfacesToBreathe(TestContext t) {
        sea(t);
        watcher(t);
        EntityOrca orca = t.spawnAt(EntityOrca::new, -8, -3, 0, false);
        orca.setAir(100);
        runs(t, orca);
        t.sequence()
            .waitUntil("it has its air back", () -> orca.getAir() == EntityOrca.MAX_AIR, 300)
            .succeed();
    }

    @GameTest(timeout = 500, description = "an orca hit by a player on the bank breaches at them")
    public static void breachesAtThePlayerOnTheBank(TestContext t) {
        sea(t);
        TestPlayer player = t.player("Player", 5, 0)
            .undying();
        EntityOrca orca = t.spawnAt(EntityOrca::new, -5, -3, 0, false);
        runs(t, orca);
        t.sequence()
            .waitTicks(10)
            .then(() -> orca.attackEntityFrom(DamageSource.causePlayerDamage(player.entity()), 1))
            .waitUntil("it hit the player", player::wasHurt, 400)
            .succeed();
    }

    @GameTest(timeout = 400, description = "an orca swims to a player swimming nearby and gives them Orca's Might")
    public static void swimsWithASwimmer(TestContext t) {
        sea(t);
        TestPlayer swimmer = t.player("Swimmer", -3, 6)
            .sprint(true);
        EntityOrca orca = t.spawnAt(EntityOrca::new, -14, -3, -4, false);
        runs(t, orca);
        t.sequence()
            .waitUntil(
                "the swimmer has Orca's Might",
                () -> swimmer.entity()
                    .isPotionActive(ModEffects.ORCAS_MIGHT),
                300)
            .succeed();
    }
}
