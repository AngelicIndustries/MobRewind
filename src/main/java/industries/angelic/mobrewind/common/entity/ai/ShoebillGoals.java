/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.entity.EntityShoebill;

/** The shoebill's own goals on Behavioral. */
public final class ShoebillGoals {

    /** Alex's Mobs' {@code AnimalAIWadeSwimming}: in water deeper than a block, or lava, it swims up. */
    public static final class Wade extends ModernGoal<EntityShoebill> {

        public Wade(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mob.isInWater() && mob.waterDepth() > 1 || mob.handleLavaMovement();
        }

        @Override
        public void tick() {
            if (random().nextFloat() < 0.8F) jumpControl().jump();
        }
    }

    /**
     * Alex's Mobs' {@code ShoebillAIFish}: on foot and off its cooldown, one check in thirty it looks for shore water
     * within 16 blocks, or fishes where it stands in water; it walks there, stands still facing the water for over a
     * second and fishes, then waits 1200 to 2399 of its ticks, less for each lure it ate. It gives up after 3600 of
     * its ticks on the way.
     */
    public static final class Fish extends ModernGoal<EntityShoebill> {

        private static final int[][] HORIZONTALS = { { 0, -1 }, { 0, 1 }, { -1, 0 }, { 1, 0 } };
        private ChunkCoordinates water, target;
        private int idleTime, navigateTime;

        public Fish(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.isFlying() && mob.calm()
                && mob.fishingCooldown == 0
                && !mob.hasPendingCatch()
                && random().nextInt(30) == 0) {
                int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
                    z = MathHelper.floor_double(mob.posZ);
                if (mob.isInWater()) {
                    water = target = new ChunkCoordinates(x, y, z);
                    return true;
                }
                water = generateTarget(x, y, z);
                if (water != null) {
                    target = landBeside(water);
                    return target != null;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && mob.fishingCooldown == 0 && mob.revengeCooldown == 0 && !mob.isFlying();
        }

        @Override
        public void start() {
            mob.setFishing(true);
        }

        @Override
        public void stop() {
            target = water = null;
            idleTime = navigateTime = 0;
            mob.setFishing(false);
            mob.fishIdle = 0;
            navigation().stop();
        }

        @Override
        public void tick() {
            if (target == null || water == null) return;
            double x = water.posX + 0.5D, y = water.posY + 0.5D, z = water.posZ + 0.5D;
            if (mob.getDistanceSq(x, y, z) <= 1.0D) {
                navigateTime = 0;
                // Faces the water, as quickly as its size lets it turn.
                lookControl().setLookAt(x, water.posY, z, 30, 30);
                navigation().stop();
                mob.fishIdle = ++idleTime;
                if (idleTime > 25) mob.setAnimation(EntityShoebill.ANIMATION_FISH);
                if (idleTime > 45 && mob.getAnimation() == EntityShoebill.ANIMATION_FISH) {
                    mob.finishFishing();
                    stop();
                }
            } else {
                ++navigateTime;
                navigation().moveTo(water.posX, water.posY, water.posZ, 1.2D);
            }
            if (navigateTime > 3600) stop();
        }

        private ChunkCoordinates generateTarget(int x, int y, int z) {
            ChunkCoordinates found = null;
            for (int i = 0; i < 15; ++i) {
                int tx = x + random().nextInt(32) - 16, ty = y + 3, tz = z + random().nextInt(32) - 16;
                if (!mob.worldObj.blockExists(tx, ty, tz)) continue;
                while (ty > 1 && mob.worldObj.isAirBlock(tx, ty, tz)) ty--;
                if (landBeside(new ChunkCoordinates(tx, ty, tz)) != null) found = new ChunkCoordinates(tx, ty, tz);
            }
            return found;
        }

        /** {@code getLandPos}: a dry block beside water, with no liquid above it. */
        private ChunkCoordinates landBeside(ChunkCoordinates pos) {
            if (mob.worldObj.getBlock(pos.posX, pos.posY, pos.posZ)
                .getMaterial() != Material.water) return null;
            for (int[] d : HORIZONTALS) {
                int tx = pos.posX + d[0], tz = pos.posZ + d[1];
                if (!mob.worldObj.getBlock(tx, pos.posY, tz)
                    .getMaterial()
                    .isLiquid()
                    && !mob.worldObj.getBlock(tx, pos.posY + 1, tz)
                        .getMaterial()
                        .isLiquid())
                    return new ChunkCoordinates(tx, pos.posY, tz);
            }
            return null;
        }
    }

    /**
     * Alex's Mobs' {@code ShoebillAIFlightFlee}: hurt on the ground, it takes off and flies to spots 9 to 33 blocks
     * off, 4 to 13 up once over 8, and when its alarm is over flies down to land, for at least 15 of its ticks. Loaded
     * in flight, it lands.
     */
    public static final class FlightFlee extends ModernGoal<EntityShoebill> {

        private double[] target;
        private int executionTime;

        public FlightFlee(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            // Saved in flight and loaded again, it is still flying with no flight running: it lands.
            return mob.revengeCooldown > 0 && mob.onGround || mob.isFlying();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isFlying() && (executionTime < 15 || !mob.onGround);
        }

        @Override
        public void start() {
            if (mob.onGround) mob.setFlying(true);
        }

        @Override
        public void stop() {
            target = null;
            executionTime = 0;
            mob.setFlying(false);
            navigation().stop();
            moveControl().stop();
        }

        @Override
        public void tick() {
            ++executionTime;
            if (target == null) target = mob.revengeCooldown == 0 ? grounding() : away();
            if (target != null) {
                navigation().moveTo(target[0], target[1], target[2], 1.0D);
                if (mob.getDistanceSq(target[0], target[1], target[2]) < 4.0D) target = null;
            }
            if (mob.revengeCooldown == 0 && (mob.isInWater() || !mob.worldObj.isAirBlock(
                MathHelper.floor_double(mob.posX),
                MathHelper.floor_double(mob.posY) - 1,
                MathHelper.floor_double(mob.posZ)))) {
                stop();
            }
        }

        private int[] radial() {
            float radius = -9.45F - random().nextInt(24);
            float neg = random().nextBoolean() ? 1.0F : -1.0F;
            float angle = (float) Math.PI / 180F * mob.renderYawOffset + 3.15F + random().nextFloat() * neg;
            return new int[] { MathHelper.floor_double(mob.posX + radius * MathHelper.sin((float) Math.PI + angle)),
                MathHelper.floor_double(mob.posZ + radius * MathHelper.cos(angle)) };
        }

        private double[] away() {
            int[] at = radial();
            int ground = mob.worldObj.getHeightValue(at[0], at[1]);
            int distFromGround = (int) mob.posY - ground;
            // Over 8 up, 4 to 13 above the ground there; Alex's Mobs takes that as a height above the void.
            int y = distFromGround > 8 ? ground + 4 + random().nextInt(10) : (int) mob.posY + random().nextInt(6) + 1;
            double[] spot = { at[0] + 0.5D, y + 0.5D, at[1] + 0.5D };
            return !mob.isTargetBlocked(spot[0], spot[1], spot[2])
                && mob.getDistanceSq(spot[0], spot[1], spot[2]) > 6.0D ? spot : null;
        }

        private double[] grounding() {
            int[] at = radial();
            int ground = mob.worldObj.getHeightValue(at[0], at[1]);
            return !mob.isTargetBlocked(at[0] + 0.5D, ground + 1.5D, at[1] + 0.5D)
                ? new double[] { at[0] + 0.5D, ground + 0.5D, at[1] + 0.5D }
                : null;
        }
    }

    private ShoebillGoals() {}
}
