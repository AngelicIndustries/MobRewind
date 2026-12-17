package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.EntityPig;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityAnteater;
import industries.angelic.mobrewind.common.entity.EntityBunfungus;
import industries.angelic.mobrewind.common.entity.EntityFroststalker;
import industries.angelic.mobrewind.common.entity.EntityGeladaMonkey;
import industries.angelic.mobrewind.common.entity.EntityGorilla;
import industries.angelic.mobrewind.common.entity.EntityOrca;
import industries.angelic.mobrewind.common.entity.EntitySkelewag;
import industries.angelic.mobrewind.common.entity.EntityTusklin;

/** Check net motion after both the animated impulse and vanilla damage recoil on the server. */
public final class MobRewindCombatGameTests {

    private MobRewindCombatGameTests() {}

    private static <E extends EntityLiving & IAnimatedEntity> EntityPig hit(TestContext t, E mob, Animation attack,
        int tick) {
        EntityPig victim = t.spawnVanilla(EntityPig::new, 0, mob instanceof EntityOrca ? 3 : 2);
        mob.setAttackTarget(victim);
        mob.setAnimation(attack);
        mob.setAnimationTick(tick);
        mob.onUpdate();
        t.check(victim.hurtTime > 0, "no hit at tick " + tick);
        return victim;
    }

    // Damage first gives 0.4 along +Z. The animated strike halves that and adds a yaw-relative impulse.
    private static <E extends EntityLiving & IAnimatedEntity> void directed(TestContext t, E mob, Animation attack,
        int tick, double yawOffset, double strength) {
        EntityPig victim = hit(t, mob, attack, tick);
        double angle = Math.toRadians(mob.rotationYaw + yawOffset);
        checkMotion(t, victim, -strength * Math.sin(angle), .2 + strength * Math.cos(angle));
    }

    // For these attacks the inward impulse precedes damage. Vanilla halves it and adds 0.4 outward.
    private static <E extends EntityLiving & IAnimatedEntity> void radial(TestContext t, E mob, Animation attack,
        int tick, double net) {
        checkMotion(t, hit(t, mob, attack, tick), 0, net);
    }

    private static void checkMotion(TestContext t, EntityPig victim, double x, double z) {
        t.check(
            Math.abs(victim.motionX - x) < .005 && Math.abs(victim.motionZ - z) < .005,
            "expected " + x + ", " + z + " got " + victim.motionX + ", " + victim.motionZ);
        t.sequence()
            .succeed();
    }

    @GameTest(description = "Tusklin fling hit frame and knockback")
    public static void tusklinFling(TestContext t) {
        directed(t, t.spawn(EntityTusklin::new, 0, 0), EntityTusklin.ANIMATION_FLING, 6, 0, .9);
    }

    @GameTest(description = "Tusklin gore l hit frame and knockback")
    public static void tusklinGoreL(TestContext t) {
        directed(t, t.spawn(EntityTusklin::new, 0, 0), EntityTusklin.ANIMATION_GORE_L, 6, -90, .5);
    }

    @GameTest(description = "Tusklin gore r hit frame and knockback")
    public static void tusklinGoreR(TestContext t) {
        directed(t, t.spawn(EntityTusklin::new, 0, 0), EntityTusklin.ANIMATION_GORE_R, 6, 90, .5);
    }

    @GameTest(description = "Anteater slash l hit frame and knockback")
    public static void anteaterSlashL(TestContext t) {
        directed(t, t.spawn(EntityAnteater::new, 0, 0), EntityAnteater.ANIMATION_SLASH_L, 7, 90, .5);
    }

    @GameTest(description = "Anteater slash r hit frame and knockback")
    public static void anteaterSlashR(TestContext t) {
        directed(t, t.spawn(EntityAnteater::new, 0, 0), EntityAnteater.ANIMATION_SLASH_R, 7, -90, .5);
    }

    @GameTest(description = "Orca tailswing hit frame and knockback")
    public static void orcaTailswing(TestContext t) {
        directed(t, t.spawn(EntityOrca::new, 0, 0), EntityOrca.ANIMATION_TAILSWING, 6, 0, 1);
    }

    @GameTest(description = "Gorilla attack hit frame and knockback")
    public static void gorillaAttack(TestContext t) {
        radial(t, t.spawn(EntityGorilla::new, 0, 0), EntityGorilla.ANIMATION_ATTACK, 10, -.1);
    }

    @GameTest(description = "Skelewag stab hit frame and knockback")
    public static void skelewagStab(TestContext t) {
        radial(t, t.spawn(EntitySkelewag::new, 0, 0), EntitySkelewag.ANIMATION_STAB, 7, -.1);
    }

    @GameTest(description = "GeladaMonkey swipe l hit frame and knockback")
    public static void geladaMonkeySwipeL(TestContext t) {
        radial(t, t.spawn(EntityGeladaMonkey::new, 0, 0), EntityGeladaMonkey.ANIMATION_SWIPE_L, 7, .2);
    }

    @GameTest(description = "Bunfungus slam hit frame and knockback")
    public static void bunfungusSlam(TestContext t) {
        radial(t, t.spawn(EntityBunfungus::new, 0, 0), EntityBunfungus.ANIMATION_SLAM, 5, .3);
    }

    @GameTest(description = "Froststalker shove hit frame and knockback")
    public static void froststalkerShove(TestContext t) {
        radial(t, t.spawn(EntityFroststalker::new, 0, 0), EntityFroststalker.ANIMATION_SHOVE, 8, .3);
    }
}
