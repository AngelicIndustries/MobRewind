package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityCatfish;
import industries.angelic.mobrewind.common.entity.EntityCombJelly;
import industries.angelic.mobrewind.common.entity.EntityDevilsHolePupfish;
import industries.angelic.mobrewind.common.entity.EntityFrilledShark;
import industries.angelic.mobrewind.common.entity.EntityGiantSquid;
import industries.angelic.mobrewind.common.entity.EntityMimicOctopus;
import industries.angelic.mobrewind.common.entity.EntityMudskipper;
import industries.angelic.mobrewind.common.entity.EntityRainFrog;
import industries.angelic.mobrewind.common.entity.EntitySeaBear;
import industries.angelic.mobrewind.common.entity.EntitySkelewag;
import industries.angelic.mobrewind.common.entity.EntityStraddler;
import industries.angelic.mobrewind.common.entity.EntityStradpole;
import industries.angelic.mobrewind.common.entity.EntityTerrapin;
import industries.angelic.mobrewind.common.entity.EntityTriops;

/** Legs swing as fast as in Alex's Mobs: each mob's own measure of how far it went, not vanilla's. */
public final class MobRewindGaitGameTests {

    private MobRewindGaitGameTests() {}

    /** One tick of travel a twentieth of a block across, from a standstill; the limb amount it ends on. */
    private static float stepFromRest(EntityLivingBase mob) {
        mob.limbSwingAmount = mob.prevLimbSwingAmount = 0;
        mob.motionX = mob.motionY = mob.motionZ = 0;
        mob.prevPosX = mob.posX - .05;
        mob.prevPosZ = mob.posZ;
        mob.moveEntityWithHeading(0, 0);
        return mob.limbSwingAmount;
    }

    @GameTest(description = "swimmers advance their own gait once in water, even when they skip vanilla travel")
    public static void swimGait(TestContext t) {
        t.fill(-4, 0, -4, 4, 6, 4, Blocks.water);
        swimStep(t, new EntityCatfish(t.world()), .08F);
        swimStep(t, new EntityCombJelly(t.world()), .08F);
        swimStep(t, new EntityDevilsHolePupfish(t.world()), .08F);
        swimStep(t, new EntityFrilledShark(t.world()), .16F);
        swimStep(t, new EntityGiantSquid(t.world()), .16F);
        EntityMimicOctopus octopus = new EntityMimicOctopus(t.world());
        // It starts with the grounded pose, then eases into its slower swimming stroke.
        swimStep(t, octopus, .16F);
        octopus.groundProgress = 0;
        swimStep(t, octopus, .08F);
        swimStep(t, new EntityMudskipper(t.world()), .16F);
        swimStep(t, new EntitySeaBear(t.world()), .08F);
        swimStep(t, new EntitySkelewag(t.world()), .08F);
        swimStep(t, new EntityTerrapin(t.world()), .4F);
        swimStep(t, new EntityTriops(t.world()), .12F);
        t.sequence()
            .succeed();
    }

    private static void swimStep(TestContext t, EntityLivingBase mob, float expected) {
        mob.setPosition(t.x(0), t.y(2), t.z(0));
        mob.handleWaterMovement();
        mob.prevPosY = mob.posY;
        String name = mob.getClass()
            .getSimpleName();
        t.check(mob.isInWater(), name + " is dry");
        float amount = stepFromRest(mob);
        t.check(Math.abs(amount - expected) < .001, name + " gait " + amount + ", expected " + expected);
    }

    @GameTest(description = "on dry ground the straddler and stradpole take just one gait step")
    public static void dryLandGait(TestContext t) {
        EntityStraddler adult = t.spawn(EntityStraddler::new, -2, 0);
        EntityStradpole larva = t.spawn(EntityStradpole::new, 2, 0);
        float a = stepFromRest(adult), b = stepFromRest(larva);
        t.check(Math.abs(a - .08F) < 1E-4 && Math.abs(b - .08F) < 1E-4, "first steps were " + a + " and " + b);
        t.check(adult.prevLimbSwingAmount == 0 && larva.prevLimbSwingAmount == 0, "lost the starting pose");
        t.sequence()
            .succeed();
    }

    @GameTest(
        timeout = 100,
        description = "a step's gait follows Alex's Mobs' gain: 32 for the terrapin, 8 for the mudskipper, vanilla's 4 for the rain frog")
    public static void gainsMatchAlexsMobs(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityTerrapin terrapin = t.spawn(EntityTerrapin::new, -3, 0);
        EntityMudskipper mudskipper = t.spawn(EntityMudskipper::new, 0, 0);
        EntityRainFrog frog = t.spawn(EntityRainFrog::new, 3, 0);
        t.sequence()
            .waitTicks(40)
            .then(() -> {
                // The rain frog's own gain of 128 in Alex's Mobs has an old signature and never runs there.
                float terrapinAmount = stepFromRest(terrapin), mudskipperAmount = stepFromRest(mudskipper),
                    frogAmount = stepFromRest(frog);
                t.check(Math.abs(terrapinAmount - .4F) < 1E-4, "terrapin's step gives " + terrapinAmount + ", not .4");
                t.check(
                    Math.abs(mudskipperAmount - .16F) < 1E-4,
                    "mudskipper's step gives " + mudskipperAmount + ", not .16");
                t.check(Math.abs(frogAmount - .08F) < 1E-4, "rain frog's step gives " + frogAmount + ", not .08");
            })
            .succeed();
    }
}
