/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.mobrewind.common.entity.EntityEmu;

public final class EmuGoals {

    /** Modern tag-backed temptation: choose a food-holding player, with a 100-world-tick retry delay. */
    public static final class Tempt extends EntityAIBase {

        private final EntityEmu emu;
        private net.minecraft.entity.player.EntityPlayer player;
        private int retryAt;

        public Tempt(EntityEmu emu) {
            this.emu = emu;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (emu.isNoAI() || emu.ticksExisted < retryAt) return false;
            player = null;
            double nearest = 100;
            for (Object o : emu.worldObj.playerEntities) {
                net.minecraft.entity.player.EntityPlayer p = (net.minecraft.entity.player.EntityPlayer) o;
                double d = emu.getDistanceSqToEntity(p);
                if (p.isEntityAlive() && d < nearest
                    && org.fentanylsolutions.mobrewind.api.emu.EmuRegistry.isFood(p.getHeldItem())) {
                    player = p;
                    nearest = d;
                }
            }
            return player != null;
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void resetTask() {
            player = null;
            retryAt = emu.ticksExisted + 100;
            emu.getNavigator()
                .clearPathEntity();
        }

        @Override
        public void updateTask() {
            if (player == null || (emu.ticksExisted & 1) != 0) return;
            emu.getLookHelper()
                .setLookPositionWithEntity(player, 30, 30);
            if (emu.getDistanceSqToEntity(player) < 6.25) emu.getNavigator()
                .clearPathEntity();
            else emu.getNavigator()
                .tryMoveToEntityLiving(player, 1.1);
        }
    }

    public static final class Move extends EntityMoveHelper {

        private final EntityEmu emu;
        private double x, y, z, speed;
        private boolean moving;

        public Move(EntityEmu emu) {
            super(emu);
            this.emu = emu;
        }

        @Override
        public void setMoveTo(double x, double y, double z, double speed) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.speed = speed;
            moving = speed > 0;
        }

        @Override
        public boolean isUpdating() {
            return moving;
        }

        @Override
        public double getSpeed() {
            return speed;
        }

        public void stop() {
            moving = false;
            emu.setMoveForward(0);
            emu.moveStrafing = 0;
        }

        @Override
        public void onUpdateMoveHelper() {
            emu.setMoveForward(0);
            emu.moveStrafing = 0;
            if (!moving || emu.isNoAI() || emu.isDodging()) {
                moving = false;
                return;
            }
            moving = false;
            double dx = x - emu.posX, dz = z - emu.posZ, d2 = dx * dx + dz * dz;
            if (d2 < .0025) return;
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            emu.rotationYaw += MathHelper
                .clamp_float(MathHelper.wrapAngleTo180_float(desired - emu.rotationYaw), -15, 15);
            emu.renderYawOffset = emu.rotationYaw;
            double align = Math
                .max(0, Math.cos(Math.toRadians(MathHelper.wrapAngleTo180_float(desired - emu.rotationYaw))));
            emu.setAIMoveSpeed(
                (float) (speed * align
                    * Math.min(1, Math.sqrt(d2) / .4)
                    * emu.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue()));
            if (y - emu.posY > emu.stepHeight && d2 < Math.max(1, emu.width)) emu.getJumpHelper()
                .setJumping();
        }
    }

    /** Modern every-tick melee cadence; legacy AttackOnCollide attacks every tick at close range. */
    public static final class Melee extends EntityAIBase {

        private final EntityEmu emu;
        private int attackDelay, pathDelay;

        public Melee(EntityEmu emu) {
            this.emu = emu;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return !emu.isChild() && !emu.isNoAI()
                && emu.getRevengeCooldown() <= 0
                && emu.getAttackTarget() != null
                && emu.getAttackTarget()
                    .isEntityAlive();
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void startExecuting() {
            pathDelay = 0;
            attackDelay = 0;
        }

        @Override
        public void resetTask() {
            emu.getNavigator()
                .clearPathEntity();
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = emu.getAttackTarget();
            if (target == null) return;
            emu.getLookHelper()
                .setLookPositionWithEntity(target, 30, 30);
            if (--pathDelay <= 0) {
                pathDelay = 4 + emu.getRNG()
                    .nextInt(7);
                if (!emu.getNavigator()
                    .tryMoveToEntityLiving(target, 1.3)) pathDelay += 15;
            }
            attackDelay = Math.max(0, attackDelay - 1);
            if (attackDelay == 0
                && emu.getDistanceSq(target.posX, target.boundingBox.minY, target.posZ)
                    <= reach(emu.width, target.width)
                && emu.getEntitySenses()
                    .canSee(target)) {
                attackDelay = 20;
                emu.attackEntityAsMob(target);
            }
        }

        public static double reach(float width, float targetWidth) {
            return width * 2F * width * 2F + targetWidth + 2.5;
        }
    }

    public static final class Panic extends EntityAIBase {

        private final EntityEmu emu;
        private Vec3 destination;

        public Panic(EntityEmu emu) {
            this.emu = emu;
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase danger = emu.getAITarget();
            if (emu.isNoAI() || danger == null || !danger.isEntityAlive()) return false;
            if (emu.isBurning()) {
                int cx = MathHelper.floor_double(emu.posX), cy = MathHelper.floor_double(emu.posY),
                    cz = MathHelper.floor_double(emu.posZ);
                double best = Double.MAX_VALUE;
                destination = null;
                for (int x = cx - 5; x <= cx + 5; x++)
                    for (int y = cy - 4; y <= cy + 4; y++) for (int z = cz - 5; z <= cz + 5; z++)
                        if (emu.worldObj.blockExists(x, y, z) && emu.worldObj.getBlock(x, y, z)
                            .getMaterial() == Material.water) {
                                double d = emu.getDistanceSq(x + .5, y, z + .5);
                                if (d < best) {
                                    best = d;
                                    destination = Vec3.createVectorHelper(x + .5, y, z + .5);
                                }
                            }
                if (destination != null) return true;
            }
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
                emu.posX - 14.5,
                emu.posY - 14.5,
                emu.posZ - 14.5,
                emu.posX + 15.5,
                emu.posY + 15.5,
                emu.posZ + 15.5);
            for (Object o : emu.worldObj.getEntitiesWithinAABB(EntityEmu.class, box)) {
                EntityEmu other = (EntityEmu) o;
                if (!other.isNoAI() && other != danger) other.setRevengeTarget(danger);
            }
            destination = RandomPositionGenerator.findRandomTargetBlockAwayFrom(
                emu,
                16,
                7,
                Vec3.createVectorHelper(danger.posX, danger.posY, danger.posZ));
            return destination != null;
        }

        @Override
        public boolean continueExecuting() {
            return !emu.isNoAI() && emu.getAITarget() != null
                && emu.getAITarget()
                    .isEntityAlive()
                && !emu.getNavigator()
                    .noPath();
        }

        @Override
        public void startExecuting() {
            emu.getNavigator()
                .tryMoveToXYZ(destination.xCoord, destination.yCoord, destination.zCoord, 1.5);
        }

        @Override
        public void resetTask() {
            emu.getNavigator()
                .clearPathEntity();
        }
    }

    private EmuGoals() {}
}
