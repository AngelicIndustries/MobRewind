/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.entity.EntityLivingBase;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.entity.EntityStraddler;

/** The straddler's own goals on Behavioral. */
public final class StraddlerGoals {

    /**
     * Alex's Mobs' {@code StraddlerAIShoot}, its bow-like attack: it closes in until it has seen its target for a
     * second within 16 blocks, then strafes about it, now and then switching side or backing off, keeping between a
     * quarter and three quarters of that range, and launches a stradpole whenever it sees it. Alex's Mobs turns the
     * body at once to face the target as it strafes; here it turns as fast as its size lets it.
     */
    public static final class Shoot extends ModernGoal<EntityStraddler> {

        private static final double RANGE = 16 * 16;
        private int seeTime, strafingTime = -1;
        private boolean clockwise, backwards;

        public Shoot(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.getAttackTarget() != null && mob.shouldShoot();
        }

        @Override
        public boolean canContinueToUse() {
            return (canUse() || !navigation().isDone()) && mob.shouldShoot();
        }

        @Override
        public void stop() {
            seeTime = 0;
            strafingTime = -1;
            navigation().stop();
            moveControl().stop();
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            double distance = mob.getDistanceSq(target.posX, target.posY, target.posZ);
            boolean sight = mob.getEntitySenses()
                .canSee(target);
            if (sight != seeTime > 0) seeTime = 0;
            seeTime += sight ? 1 : -1;
            if (distance <= RANGE && seeTime >= 20) {
                navigation().stop();
                ++strafingTime;
            } else {
                navigation().moveTo(target, 0.5D);
                strafingTime = -1;
            }
            if (strafingTime >= 20) {
                if (random().nextFloat() < 0.3F) clockwise = !clockwise;
                if (random().nextFloat() < 0.3F) backwards = !backwards;
                strafingTime = 0;
            }
            if (strafingTime > -1) {
                if (distance > RANGE * 0.75F) backwards = false;
                else if (distance < RANGE * 0.25F) backwards = true;
                moveControl().strafe(backwards ? -0.5F : 0.5F, clockwise ? 0.5F : -0.5F, target);
            }
            lookControl().setLookAt(target, 30, 30);
            if (sight && mob.validTarget(target)) mob.startLaunch();
        }
    }

    private StraddlerGoals() {}
}
