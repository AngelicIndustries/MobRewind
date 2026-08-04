package org.fentanylsolutions.mobrewind.common.entity.ai;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityCreature;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/** Backports the land-biased position selection used by modern AnimalAIWanderRanged. */
public final class ModernLandRandomStrollGoal extends ModernRandomStrollGoal {

    private static final int CANDIDATE_COUNT = 10;
    private static final float DEFAULT_POSITION_CHANCE = 0.001F;

    public ModernLandRandomStrollGoal(EntityCreature creature, double speed, int modernInterval, int horizontalRange,
        int verticalRange) {
        super(creature, speed, modernInterval, horizontalRange, verticalRange);
    }

    @Override
    protected Vec3 findTarget() {
        if (creature.isInWater() || creature.getRNG()
            .nextFloat() >= DEFAULT_POSITION_CHANCE) {
            Vec3 landTarget = findLandTarget();
            if (landTarget != null) return landTarget;
        }
        return super.findTarget();
    }

    @Override
    protected boolean shouldCheckNoActionTime() {
        return !creature.isInWater();
    }

    @Override
    protected boolean shouldBypassInterval() {
        return creature.isInWater();
    }

    private Vec3 findLandTarget() {
        Random random = creature.getRNG();
        int centerX = MathHelper.floor_double(creature.posX);
        int centerY = MathHelper.floor_double(creature.posY);
        int centerZ = MathHelper.floor_double(creature.posZ);
        int targetRange = creature.isInWater() ? Math.min(
            horizontalRange,
            Math.max(
                1,
                MathHelper.floor_float(
                    creature.getNavigator()
                        .getPathSearchRange())))
            : horizontalRange;
        float bestWeight = -Float.MAX_VALUE;
        Vec3 bestTarget = null;

        for (int attempt = 0; attempt < CANDIDATE_COUNT; attempt++) {
            int x = centerX + random.nextInt(targetRange * 2) - targetRange;
            int z = centerZ + random.nextInt(targetRange * 2) - targetRange;
            int y = creature.worldObj.getTopSolidOrLiquidBlock(x, z);
            if (y < 0 || Math.abs(y - centerY) > verticalRange || !creature.worldObj.blockExists(x, y, z)) continue;
            if (creature.hasHome() && !creature.isWithinHomeDistance(x, y, z)) continue;

            Block destination = creature.worldObj.getBlock(x, y, z);
            Material destinationMaterial = destination.getMaterial();
            Material floorMaterial = creature.worldObj.getBlock(x, y - 1, z)
                .getMaterial();
            if (destinationMaterial.isLiquid() || destinationMaterial.blocksMovement()
                || !floorMaterial.blocksMovement()) continue;

            float weight = creature.getBlockPathWeight(x, y, z);
            if (weight > bestWeight) {
                bestWeight = weight;
                bestTarget = Vec3.createVectorHelper(x + 0.5D, y, z + 0.5D);
            }
        }
        return bestTarget;
    }
}
