/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.mantisshrimp.MantisShrimpRegistry;
import industries.angelic.mobrewind.common.entity.EntityMantisShrimp;

/** The mantis shrimp's own goals on Behavioral. */
public final class MantisShrimpGoals {

    /** A goal that moves it and looks, and stops it when it ends. */
    private abstract static class Move extends ModernGoal<EntityMantisShrimp> {

        Move(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public void stop() {
            halt();
        }

        void halt() {
            navigation().stop();
            moveControl().stop();
        }

        boolean free() {
            return mob.free();
        }

        void navigate(double x, double y, double z, double speed) {
            navigation().moveTo(x, y, z, speed);
        }

        boolean water(int x, int y, int z) {
            return mob.worldObj.blockExists(x, y, z) && mob.worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water;
        }

        boolean stand(int x, int y, int z) {
            return mob.canStand(x, y, z);
        }
    }

    /** Its sit command: it stays put. */
    public static final class Sit extends ModernGoal<EntityMantisShrimp> {

        public Sit(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mob.isSitting();
        }

        @Override
        public void start() {
            navigation().stop();
            moveControl().stop();
        }

        @Override
        public void tick() {
            navigation().stop();
        }
    }

    /** Modern's {@code BreedGoal(0.8)}, while it isn't sitting, dropping its target as it starts. */
    public static final class Breed extends BreedGoal<EntityMantisShrimp> {

        public Breed(String path, NavProfile nav) {
            super(path, nav, .8);
        }

        @Override
        public boolean canUse() {
            return !mob.isSitting() && super.canUse();
        }

        @Override
        public void start() {
            mob.setAttackTarget(null);
            super.start();
        }
    }

    /** Alex's Mobs' {@code MeleeAttackGoal(1.2, false)}, with its punch: within reach and a clear line, it punches. */
    public static final class Melee extends Move {

        private int cooldown, repath;

        public Melee(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public boolean canUse() {
            return !mob.isSitting() && !mob.isInLove() && mob.validVictim(mob.getAttackTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            EntityLivingBase e = mob.getAttackTarget();
            if (!mob.validVictim(e)) return;
            lookControl().setLookAt(e, 10, 40);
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

    /**
     * Alex's Mobs' {@code FollowOwner(1.3, 4, 2)}: from 4 blocks off it follows its owner to within 2, and from 12
     * teleports beside them, where it can stand and breathe.
     */
    public static final class Follow extends Move {

        private EntityLivingBase owner;
        private int repath;

        public Follow(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
            owner = mob.getOwner();
            return free() && mob.getCommand() == 1
                && owner != null
                && owner.isEntityAlive()
                && mob.getDistanceSqToEntity(owner) >= 16;
        }

        @Override
        public boolean canContinueToUse() {
            return free() && mob.getCommand() == 1
                && owner != null
                && owner.isEntityAlive()
                && mob.getDistanceSqToEntity(owner) > 4;
        }

        @Override
        public void tick() {
            lookControl().setLookAt(owner, 10, 40);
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
                        if (mob.canTeleportTo(x, y, z)) {
                            mob.setPositionAndUpdate(x + .5, y, z + .5);
                            halt();
                            mob.trace("FOLLOW_TELEPORT");
                            return;
                        }
                    }
                }
                navigate(owner.posX, owner.posY, owner.posZ, 1.3);
            }
        }
    }

    /** Modern's {@code TemptGoal(1.0)} for what tames or breeds it. */
    public static final class Tempt extends Move {

        private EntityPlayer player;

        public Tempt(String path, NavProfile nav) {
            super(path, nav);
        }

        private boolean food(ItemStack s) {
            return MantisShrimpRegistry.tame(s) || MantisShrimpRegistry.breed(s);
        }

        @Override
        public boolean canUse() {
            if (!free()) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 10);
            return player != null && food(player.getCurrentEquippedItem());
        }

        @Override
        public boolean canContinueToUse() {
            return free() && player != null
                && player.isEntityAlive()
                && mob.getDistanceSqToEntity(player) < 100
                && food(player.getCurrentEquippedItem());
        }

        @Override
        public void tick() {
            lookControl().setLookAt(player, 10, 40);
            if (mob.getDistanceSqToEntity(player) < 6.25) halt();
            else navigate(player.posX, player.posY, player.posZ, 1);
        }
    }

    /**
     * Alex's Mobs' {@code AnimalAIFindWater} and {@code AnimalAILeaveWater} in one: holding a water bucket it leaves
     * the water for dry ground; else, on land, it goes back in.
     */
    public static final class FindWater extends Move {

        private ChunkCoordinates target;
        private boolean leave;

        public FindWater(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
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
        public boolean canContinueToUse() {
            return free() && target != null
                && leave == mob.bucket()
                && leave == mob.isInWater()
                && !navigation().isDone();
        }

        @Override
        public void start() {
            navigate(target.posX + .5, target.posY, target.posZ + .5, 1);
        }

        @Override
        public void tick() {
            navigate(target.posX + .5, target.posY, target.posZ + .5, 1);
        }
    }

    /**
     * Alex's Mobs' {@code SemiAquaticAIRandomSwimming(1.0, 30)}: one check in 30 it swims or walks to a spot up to 10
     * blocks off, in the water sometimes up to the surface.
     */
    public static final class Wander extends Move {

        private ChunkCoordinates target;

        public Wander(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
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
        public boolean canContinueToUse() {
            return free() && !navigation().isDone();
        }

        @Override
        public void start() {
            navigate(target.posX + .5, target.posY, target.posZ + .5, 1);
        }
    }

    /**
     * Alex's Mobs' {@code MantisShrimpAIBreakBlocks}: ordered to mine, it seeks blocks like the one it holds within 16
     * blocks, goes beside the nearest and punches it out in three punches.
     */
    public static final class Mine extends Move {

        private ChunkCoordinates target;
        private int search, age, punches;

        public Mine(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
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
        public boolean canContinueToUse() {
            return free() && !mob.isChild()
                && mob.getCommand() == 3
                && target != null
                && age < 1200
                && MantisShrimpWork.matching(mob, target.posX, target.posY, target.posZ);
        }

        @Override
        public void start() {
            age = punches = 0;
            mob.trace("MINE_START");
        }

        @Override
        public void stop() {
            super.stop();
            target = null;
            punches = age = 0;
            search = 50;
        }

        @Override
        public void tick() {
            if (target == null) return;
            age++;
            double dx = target.posX - MathHelper.floor_double(mob.posX),
                dz = target.posZ - MathHelper.floor_double(mob.posZ),
                dy = Math.abs(target.posY - mob.posY - mob.height * .5);
            lookControl().setLookAt(target.posX + .5, target.posY + .5, target.posZ + .5, 10, 40);
            if (dx * dx + dz * dz < 2.3 * 2.3 && dy <= 2 && mob.clearBlock(target.posX, target.posY, target.posZ)) {
                halt();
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

    /**
     * Alex's Mobs' {@code MantisShrimpAIFryRice}: holding rice it goes to a furnace within 8 blocks, lights it and
     * punches it ten seconds, then holds fried rice.
     */
    public static final class Cook extends Move {

        private ChunkCoordinates target;
        private int search, ticks, age;
        private MantisShrimpWork.Heat heat;

        public Cook(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        boolean free() {
            return mob.availableForCooking();
        }

        @Override
        public boolean canUse() {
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
        public void start() {
            ticks = age = 0;
            mob.trace("COOK_START");
        }

        @Override
        public boolean canContinueToUse() {
            return free() && target != null
                && age < 2400
                && MantisShrimpRegistry.rice(mob.getHeldItem())
                && MantisShrimpWork.furnace(mob.worldObj, target)
                && mob.worldObj.isAirBlock(target.posX, target.posY + 1, target.posZ);
        }

        @Override
        public void stop() {
            super.stop();
            if (heat != null) heat.close();
            heat = null;
            target = null;
            ticks = age = 0;
        }

        @Override
        public void tick() {
            if (target == null) return;
            age++;
            if (mob.getDistanceSq(target.posX + .5, target.posY + 1, target.posZ + .5) < 3.9F * 3.9F) {
                halt();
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
                    ChunkCoordinates spot = null;
                    for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 0; dy <= 1; dy++) {
                        // Navigator arrival radius is .5: choose inside the work radius, not its outer edge.
                        if (dx * dx + dz * dz + (dy - 1) * (dy - 1) >= 3.35F * 3.35F
                            || !stand(target.posX + dx, target.posY + dy, target.posZ + dz)) continue;
                        double distance = mob
                            .getDistanceSq(target.posX + dx + .5, target.posY + dy, target.posZ + dz + .5);
                        if (distance >= best
                            || navigation().createPath(target.posX + dx + .5, target.posY + dy, target.posZ + dz + .5)
                                == null)
                            continue;
                        best = distance;
                        spot = new ChunkCoordinates(target.posX + dx, target.posY + dy, target.posZ + dz);
                    }
                    if (spot != null) navigate(spot.posX + .5, spot.posY, spot.posZ + .5, 1);
                }
            }
        }

        public int cookingTicks() {
            return ticks;
        }
    }

    private MantisShrimpGoals() {}
}
