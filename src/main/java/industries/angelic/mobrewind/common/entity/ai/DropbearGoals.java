/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.dropbear.DropbearRegistry;
import industries.angelic.mobrewind.common.entity.EntityDropBear;

/** The drop bear's own goals on Behavioral. */
public final class DropbearGoals {

    /**
     * Alex's Mobs' {@code AIDropMelee}: hanging from a ceiling it creeps along it until it is over its prey, then
     * lets go; on the ground it runs at it; within 3 blocks it attacks. Not in the original: it watches its prey, and
     * lets go only once it can see it.
     */
    public static final class DropMelee extends ModernGoal<EntityDropBear> {

        public DropMelee(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive();
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            lookControl().setLookAt(target, 30, 30);
            if (mob.isUpsideDown()) {
                double dx = target.posX - mob.posX, dz = target.posZ - mob.posZ;
                if (dx * dx + dz * dz < 2.5D && mob.canEntityBeSeen(target)) mob.letGo();
                else moveControl().setWantedPosition(target.posX, mob.posY, target.posZ, 1.1D);
            } else if (mob.onGround) navigation().moveTo(target, 1.2D);
            if (mob.getDistanceToEntity(target) < 3 && mob.canEntityBeSeen(target)) mob.attackEntityAsMob(target);
        }

        @Override
        public void stop() {
            navigation().stop();
            moveControl().stop();
        }
    }

    /**
     * Alex's Mobs' {@code AIUpsideDownWander}: a {@code RandomStrollGoal} once in 50 ticks; hanging from a ceiling it
     * creeps at seven tenths speed to a spot under the ceiling within 8 blocks, until it is within 2.
     */
    public static final class UpsideDownWander extends RandomStrollGoal<EntityDropBear> {

        private double x, y, z;
        private boolean ceiling;

        public UpsideDownWander(String path, NavProfile nav) {
            super(path, nav, 1.0D, 50);
        }

        @Override
        protected Vec3 getPosition() {
            ceiling = mob.isUpsideDown();
            if (!ceiling) return super.getPosition();
            for (int i = 0; i < 15; i++) {
                double tx = MathHelper.floor_double(mob.posX) + random().nextInt(16) - 8 + 0.5D;
                double tz = MathHelper.floor_double(mob.posZ) + random().nextInt(16) - 8 + 0.5D;
                int roof = mob.ceiling(tx, tz, MathHelper.floor_double(mob.posY) - 2, 128);
                if (roof >= 0) {
                    x = tx;
                    y = roof - mob.height;
                    z = tz;
                    return Vec3.createVectorHelper(x, y, z);
                }
            }
            return null;
        }

        @Override
        public void start() {
            if (ceiling) moveControl().setWantedPosition(x, y, z, speedModifier * 0.7D);
            else super.start();
        }

        @Override
        public boolean canContinueToUse() {
            if (ceiling != mob.isUpsideDown()) return false;
            if (!ceiling) return super.canContinueToUse();
            double dx = mob.posX - x, dz = mob.posZ - z;
            return dx * dx + dz * dz > 4;
        }

        @Override
        public void stop() {
            super.stop();
            moveControl().stop();
        }
    }

    /**
     * Alex's Mobs' 3D target goals for players and villagers, for whatever the dropbear registry calls prey, in a box
     * from the bottom of the world to the top: from its ceiling it sees prey far below.
     */
    public static final class Prey extends EntityAINearestTarget3D<EntityDropBear, EntityLivingBase> {

        public Prey(String path, NavProfile nav) {
            super(path, nav, EntityLivingBase.class, 10, true, false, DropbearRegistry::prey);
        }

        @Override
        protected AxisAlignedBB getTargetSearchArea(double range) {
            AxisAlignedBB box = mob.boundingBox.expand(range, range, range);
            return AxisAlignedBB.getBoundingBox(box.minX, 0, box.minZ, box.maxX, 256, box.maxZ);
        }
    }

    private DropbearGoals() {}
}
