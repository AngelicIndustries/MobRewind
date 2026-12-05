package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityMudskipper;
import industries.angelic.mobrewind.common.entity.EntityRainFrog;
import industries.angelic.mobrewind.common.entity.EntityTerrapin;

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
