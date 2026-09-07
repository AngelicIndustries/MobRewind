/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.mantisshrimp.MantisShrimpRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityMantisShrimp;

public final class MantisShrimpGoals {

    private abstract static class Move extends EntityAIBase {

        final EntityMantisShrimp mob;

        Move(EntityMantisShrimp mob) {
            this.mob = mob;
            setMutexBits(3);
        }

        @Override
        public void resetTask() {
            mob.stopMoving();
        }

        boolean free() {
            return mob.free();
        }

        boolean ordinary() {
            return (mob.ticksExisted & 1) == 0;
        }

        void navigate(double x, double y, double z, double speed) {
            mob.getNavigator()
                .tryMoveToXYZ(x, y, z, speed);
        }

        boolean water(int x, int y, int z) {
            return mob.worldObj.blockExists(x, y, z) && mob.worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water;
        }

        boolean stand(int x, int y, int z) {
            return ((AmphibiousPathNavigator) mob.getNavigator()).clearWater(x, y, z);
        }
    }

    public static final class Melee extends Move {

        private int cooldown, repath;

        public Melee(EntityMantisShrimp mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            return !mob.isSitting() && !mob.isInLove() && mob.validVictim(mob.getAttackTarget());
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void updateTask() {
            EntityLivingBase e = mob.getAttackTarget();
            if (!mob.validVictim(e)) return;
            mob.getLookHelper()
                .setLookPositionWithEntity(e, 10, 40);
            if (repath-- <= 0) {
                navigate(e.posX, e.posY, e.posZ, 1.2);
                repath = 4 + mob.getRNG()
                    .nextInt(7);
            }
            if (cooldown > 0) cooldown--;
            double reach = mob.width * 2 * mob.width * 2 + e.width;
            if (cooldown == 0 && mob.getDistanceSqToEntity(e) <= reach
                && mob.clearLine(e.posX, e.posY + e.getEyeHeight() * .5, e.posZ)) {
                mob.punch();
                cooldown = 20;
            }
        }
    }

    public static final class Follow extends Move {

        private EntityLivingBase owner;
        private int repath;

        public Follow(EntityMantisShrimp mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            owner = mob.getOwner();
            return free() && mob.getCommand() == 1
                && owner != null
                && owner.isEntityAlive()
                && mob.getDistanceSqToEntity(owner) >= 16;
        }

        @Override
        public boolean continueExecuting() {
            return free() && mob.getCommand() == 1
                && owner != null
                && owner.isEntityAlive()
                && mob.getDistanceSqToEntity(owner) > 4;
        }

        @Override
        public void updateTask() {
            if (!ordinary()) return;
            mob.getLookHelper()
                .setLookPositionWithEntity(owner, 10, 40);
            if (repath-- <= 0) {
                repath = 10;
                if (mob.getDistanceSqToEntity(owner) >= 144 && !mob.getLeashed() && mob.ridingEntity == null) {
                    int ox = MathHelper.floor_double(owner.posX), oy = MathHelper.floor_double(owner.posY),
                        oz = MathHelper.floor_double(owner.posZ);
                    for (int i = 0; i < 10; i++) {
                        int dx = mob.getRNG()
                            .nextInt(7) - 3,
                            dz = mob.getRNG()
                                .nextInt(7) - 3,
                            dy = mob.getRNG()
                                .nextInt(3) - 1;
                        if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                        int x = ox + dx, y = oy + dy, z = oz + dz;
                        if (teleportable(x, y, z)) {
                            mob.setPositionAndUpdate(x + .5, y, z + .5);
                            mob.stopMoving();
                            mob.trace("FOLLOW_TELEPORT");
                            return;
                        }
                    }
                }
                navigate(owner.posX, owner.posY, owner.posZ, 1.3);
            }
        }

        public boolean teleportable(int x, int y, int z) {
            if (!stand(x, y, z)) return false;
            return water(x, y, z) || water(x, y - 1, z)
                || mob.getMoistness() >= 2000 && World.doesBlockHaveSolidTopSurface(mob.worldObj, x, y - 1, z)
                    && !mob.worldObj.getBlock(x, y - 1, z)
                        .isLeaves(mob.worldObj, x, y - 1, z);
        }
    }

    public static final class Tempt extends Move {

        private EntityPlayer player;

        public Tempt(EntityMantisShrimp mob) {
            super(mob);
        }

        private boolean food(ItemStack s) {
            return MantisShrimpRegistry.tame(s) || MantisShrimpRegistry.breed(s);
        }

        @Override
        public boolean shouldExecute() {
            if (!free()) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 10);
            return player != null && food(player.getCurrentEquippedItem());
        }

        @Override
        public boolean continueExecuting() {
            return free() && player != null
                && player.isEntityAlive()
                && mob.getDistanceSqToEntity(player) < 100
                && food(player.getCurrentEquippedItem());
        }

        @Override
        public void updateTask() {
            mob.getLookHelper()
                .setLookPositionWithEntity(player, 10, 40);
            if (mob.getDistanceSqToEntity(player) < 6.25) mob.stopMoving();
            else if (ordinary()) navigate(player.posX, player.posY, player.posZ, 1);
        }
    }

    public static final class FindWater extends Move {

        private ChunkCoordinates target;
        private boolean leave;

        public FindWater(EntityMantisShrimp mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!free() || mob.getRNG()
                .nextInt(30) != 0) return false;
            leave = mob.bucket();
            if (leave != mob.isInWater() || !leave && !mob.onGround) return false;
            int ox = MathHelper.floor_double(mob.posX), oy = MathHelper.floor_double(mob.posY),
                oz = MathHelper.floor_double(mob.posZ);
            target = null;
            for (int i = 0; i < (leave ? 64 : 15); i++) {
                int x = ox + mob.getRNG()
                    .nextInt(leave ? 47 : 16) - (leave ? 23 : 8), z = oz
                        + mob.getRNG()
                            .nextInt(leave ? 47 : 16)
                        - (leave ? 23 : 8),
                    y = oy + (leave ? 7 : 3);
                if (!mob.worldObj.blockExists(x, y, z)) continue;
                while (y > 1 && mob.worldObj.isAirBlock(x, y, z)) y--;
                if (leave) {
                    y++;
                    if (water(x, y - 1, z)) continue;
                    boolean wet = false;
                    for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                        wet |= water(x + dx, y - 1, z + dz) || water(x + dx, y, z + dz);
                    if (wet) continue;
                } else if (!water(x, y, z)) continue;
                if (stand(x, y, z)) target = new ChunkCoordinates(x, y, z);
            }
            return target != null;
        }

        @Override
        public boolean continueExecuting() {
            return free() && target != null
                && leave == mob.bucket()
                && leave == mob.isInWater()
                && !mob.getNavigator()
                    .noPath();
        }

        @Override
        public void startExecuting() {
            navigate(target.posX + .5, target.posY, target.posZ + .5, 1);
        }

        @Override
        public void updateTask() {
            if (ordinary()) navigate(target.posX + .5, target.posY, target.posZ + .5, 1);
        }
    }

    public static final class Wander extends Move {

        private ChunkCoordinates target;

        public Wander(EntityMantisShrimp mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!free() || mob.ridingEntity != null
                || mob.getRNG()
                    .nextInt(30) != 0
                || !mob.isInWater() && mob.bucket()) return false;
            int ox = MathHelper.floor_double(mob.posX), oy = MathHelper.floor_double(mob.posY),
                oz = MathHelper.floor_double(mob.posZ);
            target = null;
            boolean surface = mob.isInWater() && mob.getRNG()
                .nextFloat() < .3;
            for (int i = 0; i < 15; i++) {
                int range = i == 0 ? 7 : 10, yr = i == 0 ? 3 : 7, x = ox + mob.getRNG()
                    .nextInt(range * 2 + 1) - range, y = oy
                        + mob.getRNG()
                            .nextInt(yr * 2 + 1)
                        - yr,
                    z = oz + mob.getRNG()
                        .nextInt(range * 2 + 1) - range;
                if (surface) {
                    y = oy;
                    while (y < 253 && water(x, y, z)) y++;
                    if (!mob.worldObj.isAirBlock(x, y, z) || !mob.worldObj.isAirBlock(x, y + 1, z)) continue;
                    y--;
                }
                if (!stand(x, y, z) || mob.isInWater() && !water(x, y, z)) continue;
                target = new ChunkCoordinates(x, y, z);
                break;
            }
            return target != null;
        }

        @Override
        public boolean continueExecuting() {
            return free() && !mob.getNavigator()
                .noPath();
        }

        @Override
        public void startExecuting() {
            navigate(target.posX + .5, target.posY, target.posZ + .5, 1);
        }
    }

    public static final class Mine extends Move {

        private ChunkCoordinates target;
        private int search, age, punches;

        public Mine(EntityMantisShrimp mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!free() || mob.isChild() || mob.getCommand() != 3 || mob.getHeldItem() == null) return false;
            if (search > 0) {
                search--;
                return false;
            }
            search = 100 + mob.getRNG()
                .nextInt(200);
            target = null;
            int ox = MathHelper.floor_double(mob.posX), oy = MathHelper.floor_double(mob.posY),
                oz = MathHelper.floor_double(mob.posZ);
            double best = Double.MAX_VALUE;
            // Stream the finite source cube; only closer matching blocks need an expensive ray, no sorting/position
            // allocation.
            for (int x = ox - 16; x <= ox + 16; x++)
                for (int y = Math.max(1, oy - 16); y <= Math.min(254, oy + 16); y++)
                    for (int z = oz - 16; z <= oz + 16; z++) {
                        if (!MantisShrimpWork.matching(mob, x, y, z)) continue;
                        double dx = x + .5 - mob.posX, dy = y + .5 - mob.posY - mob.getEyeHeight(),
                            dz = z + .5 - mob.posZ, d = dx * dx + dy * dy + dz * dz;
                        if (d >= best || !touchesWater(x, y, z) || !mob.clearBlock(x, y, z)) continue;
                        best = d;
                        target = new ChunkCoordinates(x, y, z);
                    }
            return target != null;
        }

        private boolean touchesWater(int x, int y, int z) {
            return !mob.isInWater() || water(x + 1, y, z)
                || water(x - 1, y, z)
                || water(x, y + 1, z)
                || water(x, y - 1, z)
                || water(x, y, z + 1)
                || water(x, y, z - 1);
        }

        @Override
        public boolean continueExecuting() {
            return free() && !mob.isChild()
                && mob.getCommand() == 3
                && target != null
                && age < 1200
                && MantisShrimpWork.matching(mob, target.posX, target.posY, target.posZ);
        }

        @Override
        public void startExecuting() {
            age = punches = 0;
            mob.trace("MINE_START");
        }

        @Override
        public void resetTask() {
            super.resetTask();
            target = null;
            punches = age = 0;
            search = 50;
        }

        @Override
        public void updateTask() {
            if (!ordinary() || target == null) return;
            age++;
            double dx = target.posX - MathHelper.floor_double(mob.posX),
                dz = target.posZ - MathHelper.floor_double(mob.posZ),
                dy = Math.abs(target.posY - mob.posY - mob.height * .5);
            mob.getLookHelper()
                .setLookPosition(target.posX + .5, target.posY + .5, target.posZ + .5, 10, 40);
            if (dx * dx + dz * dz < 2.3 * 2.3 && dy <= 2 && mob.clearBlock(target.posX, target.posY, target.posZ)) {
                mob.stopMoving();
                if (++punches <= 2) mob.punch();
                else {
                    MantisShrimpWork.mine(mob, target);
                    target = null;
                }
            } else {
                punches = 0;
                if (age % 10 == 1) {
                    double best = Double.MAX_VALUE;
                    ChunkCoordinates move = null;
                    for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y <= 1; y++)
                        if (x * x + z * z < 2.3 * 2.3 && stand(target.posX + x, target.posY + y, target.posZ + z)) {
                            double d = mob.getDistanceSq(target.posX + x + .5, target.posY + y, target.posZ + z + .5);
                            if (d < best) {
                                best = d;
                                move = new ChunkCoordinates(target.posX + x, target.posY + y, target.posZ + z);
                            }
                        }
                    if (move != null) navigate(move.posX + .5, move.posY, move.posZ + .5, 1);
                }
            }
        }
    }

    public static final class Cook extends Move {

        private ChunkCoordinates target;
        private int search, ticks, age;
        private MantisShrimpWork.Heat heat;

        public Cook(EntityMantisShrimp mob) {
            super(mob);
        }

        @Override
        boolean free() {
            return mob.availableForCooking();
        }

        @Override
        public boolean shouldExecute() {
            if (!free() || !MantisShrimpRegistry.rice(mob.getHeldItem())) return false;
            if (search > 0) {
                search--;
                return false;
            }
            search = 100 + mob.getRNG()
                .nextInt(100);
            int ox = MathHelper.floor_double(mob.posX), oy = MathHelper.floor_double(mob.posY),
                oz = MathHelper.floor_double(mob.posZ);
            double best = Double.MAX_VALUE;
            target = null;
            for (int x = ox - 8; x <= ox + 8; x++) for (int y = Math.max(1, oy - 2); y <= Math.min(253, oy + 2); y++)
                for (int z = oz - 8; z <= oz + 8; z++) {
                    if (!mob.worldObj.blockExists(x, y, z) || !mob.worldObj.isAirBlock(x, y + 1, z)) continue;
                    ChunkCoordinates p = new ChunkCoordinates(x, y, z);
                    double d = mob.getDistanceSq(x + .5, y + 1, z + .5);
                    if (d < best && MantisShrimpWork.furnace(mob.worldObj, p)) {
                        target = p;
                        best = d;
                    }
                }
            return target != null;
        }

        @Override
        public void startExecuting() {
            ticks = age = 0;
            mob.trace("COOK_START");
        }

        @Override
        public boolean continueExecuting() {
            return free() && target != null
                && age < 2400
                && MantisShrimpRegistry.rice(mob.getHeldItem())
                && MantisShrimpWork.furnace(mob.worldObj, target)
                && mob.worldObj.isAirBlock(target.posX, target.posY + 1, target.posZ);
        }

        @Override
        public void resetTask() {
            super.resetTask();
            if (heat != null) heat.close();
            heat = null;
            target = null;
            ticks = age = 0;
        }

        @Override
        public void updateTask() {
            if (target == null) return;
            age++;
            if (mob.getDistanceSq(target.posX + .5, target.posY + 1, target.posZ + .5) < 3.9F * 3.9F) {
                mob.stopMoving();
                if (heat == null) heat = MantisShrimpWork.heat(mob, target);
                if (heat == null || !heat.valid()) {
                    if (heat != null) heat.close();
                    heat = null;
                    ticks = 0;
                    return;
                }
                mob.punch();
                if (++ticks > 200) {
                    MantisShrimpWork.cook(mob, target, heat);
                    ticks = 0;
                }
            } else {
                ticks = 0;
                if (age % 10 == 1) {
                    double best = Double.MAX_VALUE;
                    net.minecraft.pathfinding.PathEntity path = null;
                    for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 0; dy <= 1; dy++) {
                        // Navigator arrival radius is .5: choose inside the work radius, not its outer edge.
                        if (dx * dx + dz * dz + (dy - 1) * (dy - 1) >= 3.35F * 3.35F
                            || !stand(target.posX + dx, target.posY + dy, target.posZ + dz)) continue;
                        double distance = mob
                            .getDistanceSq(target.posX + dx + .5, target.posY + dy, target.posZ + dz + .5);
                        if (distance >= best) continue;
                        net.minecraft.pathfinding.PathEntity candidate = mob.getNavigator()
                            .getPathToXYZ(target.posX + dx + .5, target.posY + dy, target.posZ + dz + .5);
                        if (candidate != null) {
                            best = distance;
                            path = candidate;
                        }
                    }
                    if (path != null) mob.getNavigator()
                        .setPath(path, 1);
                }
            }
        }

        public int cookingTicks() {
            return ticks;
        }
    }

    private MantisShrimpGoals() {}
}
