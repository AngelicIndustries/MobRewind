/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.util.MathHelper;

import industries.angelic.behavioral.compat.alexsmobs.goal.MateGoal;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.platypus.PlatypusActionEvent.Kind;
import industries.angelic.mobrewind.api.platypus.PlatypusRegistry;
import industries.angelic.mobrewind.common.entity.EntityPlatypus;

/** The platypus's own goals on Behavioral. */
public final class PlatypusGoals {

    /** Alex's Mobs' {@code MateGoal}, which the platypus action event may veto; a veto lets the pair try again. */
    public static final class Mate extends MateGoal<EntityPlatypus> {

        public Mate(String path, NavProfile nav, double speed) {
            super(path, nav, speed);
        }

        @Override
        protected void breed() {
            if (mob.allowed(
                Kind.MATE,
                partner,
                MathHelper.floor_double(mob.posX),
                MathHelper.floor_double(mob.posY),
                MathHelper.floor_double(mob.posZ),
                null)) {
                super.breed();
                mob.trace("MATE");
            }
        }
    }

    /**
     * Alex's Mobs' {@code PlatypusAIDigForItems}: while it senses, one check in twenty to forty it looks for a diggable
     * block under water within 7 blocks, swims there and digs for five seconds, turning up two to six rewards; it
     * stops sensing when done. Alex's Mobs snaps its body toward the spot as it swims; its motor turns it instead.
     */
    public static final class Dig extends ModernGoal<EntityPlatypus> {

        private int x, y, z, cooldown;
        private boolean found;

        public Dig(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isSensing()) return false;
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 20 + random().nextInt(20);
            mob.setMaximumRewards(2 + random().nextInt(5));
            return found = digSpot();
        }

        @Override
        public boolean canContinueToUse() {
            return found && mob.getAttackTarget() == null
                && mob.isSensing()
                && mob.getAITarget() == null
                && PlatypusRegistry.isDiggable(mob.worldObj, x, y, z)
                && water(x, y + 1, z);
        }

        @Override
        public void tick() {
            if (mob.getDistanceSq(x + .5, y + 1.5, z + .5) < 2) {
                mob.motionY -= .01;
                navigation().stop();
                mob.advanceDig(x, y, z);
            } else {
                mob.setDigging(false);
                navigation().moveTo(x, y + 1, z, 1);
            }
        }

        @Override
        public void stop() {
            cooldown = 0;
            found = false;
            mob.endDig();
            navigation().stop();
        }

        private boolean digSpot() {
            int cx = MathHelper.floor_double(mob.posX), cy = MathHelper.floor_double(mob.posY),
                cz = MathHelper.floor_double(mob.posZ);
            if (mob.isInWater()) return seafloor(cx, cy, cz);
            for (int i = 0; i < 15; i++) {
                int tx = cx + random().nextInt(15) - 7, ty = cy + 3, tz = cz + random().nextInt(15) - 7;
                while (mob.worldObj.isAirBlock(tx, ty, tz) && ty > 1) ty--;
                if (water(tx, ty, tz) && seafloor(tx, ty, tz)) return true;
            }
            return false;
        }

        private boolean seafloor(int px, int py, int pz) {
            for (int i = 0; i < 15; i++) {
                int tx = px + random().nextInt(15) - 7, ty = py, tz = pz + random().nextInt(15) - 7;
                while (water(tx, ty, tz) && ty > 1) ty--;
                if (PlatypusRegistry.isDiggable(mob.worldObj, tx, ty, tz)) {
                    x = tx;
                    y = ty;
                    z = tz;
                    return true;
                }
            }
            return false;
        }

        private boolean water(int px, int py, int pz) {
            return mob.worldObj.getBlock(px, py, pz)
                .getMaterial() == Material.water;
        }
    }

    private PlatypusGoals() {}
}
