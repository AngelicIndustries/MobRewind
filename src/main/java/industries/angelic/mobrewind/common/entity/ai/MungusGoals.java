/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.entity.EntityBunfungus;
import industries.angelic.mobrewind.common.entity.EntityMungus;

/** The mungus's own goals on Behavioral: taking mushrooms off the ground and beaming them into the soil. */
public final class MungusGoals {

    /**
     * Alex's Mobs' {@code CreatureAITargetItems} for the mungus: a mushroom it can carry, within 10 blocks, looked for
     * with one chance in ten a check and every half second, which it walks to and takes. Taking it is one transaction
     * with its event, so the goal leaves
     * it to the mungus rather than taking from the stack itself.
     */
    public static final class Food extends ModernGoal<EntityMungus> {

        private EntityItem item;

        public Food(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.available() || mob.getMushroomCount() >= 5) return false;
            if ((mob.worldObj.getTotalWorldTime() + mob.getEntityId()) % 10L != 0L
                && (mob.getAge() >= 100 || random().nextInt(10) != 0)) return false;
            item = null;
            double best = 100;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityItem.class, mob.boundingBox.expand(10, 4, 10))) {
                EntityItem candidate = (EntityItem) o;
                double d = mob.getDistanceSqToEntity(candidate);
                if (!candidate.isDead && mob.accepts(candidate.getEntityItem()) && d < best) {
                    item = candidate;
                    best = d;
                }
            }
            return item != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.available() && item != null
                && !item.isDead
                && mob.accepts(item.getEntityItem())
                && mob.getDistanceSqToEntity(item) < 144;
        }

        @Override
        public void start() {
            mob.setBeamTarget(null);
        }

        @Override
        public void tick() {
            lookControl().setLookAt(item, 30, 30);
            navigation().moveTo(item.posX, item.posY, item.posZ, 1.0D);
            mob.takeFood(item);
        }

        @Override
        public void stop() {
            navigation().stop();
            item = null;
        }
    }

    /**
     * Alex's Mobs' {@code AITargetMushrooms}: with mushrooms to spare, every 3.5 to 11 seconds it looks for a block of
     * its kind of mushroom up to 20 blocks across and goes to where it can see it, then holds still and beams at it.
     */
    public static final class Grow extends ModernGoal<EntityMungus> {

        private int delay = 70;
        private ChunkCoordinates target;

        public Grow(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.available() || mob.getBeamCounter() < 0
                || mob.getMushroomCount() == 0
                || mob.getMushroom() == null) return false;
            if (--delay > 0) return false;
            delay = 70 + random().nextInt(150);
            int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
                z = MathHelper.floor_double(mob.posZ);
            for (int dy = -6; dy <= 4; dy++)
                for (int r = 0; r < 20; r++) for (int dx = 0; dx <= r; dx = dx > 0 ? -dx : 1 - dx)
                    for (int dz = dx < r && dx > -r ? r : 0; dz <= r; dz = dz > 0 ? -dz : 1 - dz) {
                        if (!mob.worldObj.blockExists(x + dx, y + dy, z + dz)) continue;
                        if (mob.getMushroom()
                            .matches(mob.worldObj, x + dx, y + dy, z + dz)) {
                            target = new ChunkCoordinates(x + dx, y + dy, z + dz);
                            return true;
                        }
                    }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.available() && mob.getBeamCounter() >= 0
                && target != null
                && mob.getMushroomCount() > 0
                && mob.getMushroom() != null
                && mob.getDistanceSq(target.posX + .5, target.posY + .5, target.posZ + .5) < 1024
                && mob.worldObj.blockExists(target.posX, target.posY, target.posZ)
                && mob.getMushroom()
                    .matches(mob.worldObj, target.posX, target.posY, target.posZ);
        }

        @Override
        public void start() {
            mob.setBeamTarget(null);
        }

        @Override
        public void tick() {
            if (visible(mob, target)) {
                navigation().stop();
                mob.setBeamTarget(target);
                lookControl().setLookAt(target.posX + .5, target.posY + .15, target.posZ + .5, 90, 90);
            } else {
                mob.setBeamTarget(null);
                navigation().moveTo(target.posX, target.posY, target.posZ, 1.0D);
            }
        }

        @Override
        public void stop() {
            navigation().stop();
            target = null;
            mob.setBeamTarget(null);
        }
    }

    public static boolean visible(EntityMungus mob, ChunkCoordinates target) {
        if (target == null || mob.getDistanceSq(target.posX + .5, target.posY + .15, target.posZ + .5) > 1024
            || !mob.worldObj.blockExists(target.posX, target.posY, target.posZ)) return false;
        Vec3 eye = Vec3.createVectorHelper(mob.posX, mob.posY + mob.getEyeHeight(), mob.posZ);
        int x = MathHelper.floor_double(eye.xCoord), y = MathHelper.floor_double(eye.yCoord),
            z = MathHelper.floor_double(eye.zCoord);
        if (mob.worldObj.getBlock(x, y, z)
            .isOpaqueCube()) return false;
        MovingObjectPosition hit = mob.worldObj.func_147447_a(
            eye,
            Vec3.createVectorHelper(target.posX + .5, target.posY + .15, target.posZ + .5),
            false,
            true,
            false);
        return hit == null || hit.blockX == target.posX && hit.blockY == target.posY && hit.blockZ == target.posZ;
    }

    private MungusGoals() {}

    /**
     * Alex's Mobs' {@code MungusAIAlertBunfungus}: hurt by anything but a bunfungus, it targets its attacker and calls
     * on the bunfunguses within its follow range, 10 blocks up or down, that have no target and defend it against that
     * attacker.
     */
    public static final class AlertBunfungus extends TargetGoals.HurtBy<EntityMungus> {

        public AlertBunfungus(String path, NavProfile nav) {
            super(path, nav, true, EntityBunfungus.class);
        }

        @Override
        protected void alertOthers() {
            EntityLivingBase attacker = mob.getAITarget();
            double range = getFollowDistance();
            for (Object o : mob.worldObj.getEntitiesWithinAABB(
                EntityBunfungus.class,
                AxisAlignedBB.getBoundingBox(mob.posX, mob.posY, mob.posZ, mob.posX + 1, mob.posY + 1, mob.posZ + 1)
                    .expand(range, 10, range))) {
                EntityBunfungus bunfungus = (EntityBunfungus) o;
                if (bunfungus.getAttackTarget() == null && !bunfungus.isOnSameTeam(attacker)
                    && bunfungus.defendsMungusAgainst(attacker)) bunfungus.setAttackTarget(attacker);
            }
        }
    }
}
