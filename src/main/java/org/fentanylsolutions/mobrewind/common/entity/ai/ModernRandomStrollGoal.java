package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.util.Vec3;

/** Preserves modern RandomStrollGoal timing on the slower 1.7.10 goal scheduler. */
public class ModernRandomStrollGoal extends EntityAIBase {

    private static final int LEGACY_GOAL_SELECTOR_INTERVAL = 3;

    protected final EntityCreature creature;
    private final double speed;
    protected final int horizontalRange;
    protected final int verticalRange;
    private final int executionChance;

    private double targetX;
    private double targetY;
    private double targetZ;
    private boolean forceTrigger;

    public ModernRandomStrollGoal(EntityCreature creature, double speed, int modernInterval, int horizontalRange,
        int verticalRange) {
        if (modernInterval <= 0) throw new IllegalArgumentException("modernInterval must be positive");
        this.creature = creature;
        this.speed = speed;
        this.horizontalRange = horizontalRange;
        this.verticalRange = verticalRange;
        executionChance = toLegacyExecutionChance(modernInterval);
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (creature.riddenByEntity != null) return false;
        if (!forceTrigger) {
            if (shouldCheckNoActionTime() && creature.getAge() >= 100) return false;
            if (!shouldBypassInterval() && creature.getRNG()
                .nextInt(getExecutionChance()) != 0) return false;
        }

        Vec3 target = findTarget();
        if (target == null) return false;
        targetX = target.xCoord;
        targetY = target.yCoord;
        targetZ = target.zCoord;
        forceTrigger = false;
        return true;
    }

    @Override
    public boolean continueExecuting() {
        return creature.riddenByEntity == null && !creature.getNavigator()
            .noPath();
    }

    @Override
    public void startExecuting() {
        creature.getNavigator()
            .tryMoveToXYZ(targetX, targetY, targetZ, speed);
    }

    @Override
    public void resetTask() {
        creature.getNavigator()
            .clearPathEntity();
    }

    public void trigger() {
        forceTrigger = true;
    }

    protected Vec3 findTarget() {
        return RandomPositionGenerator.findRandomTarget(creature, horizontalRange, verticalRange);
    }

    protected boolean shouldCheckNoActionTime() {
        return true;
    }

    protected boolean shouldBypassInterval() {
        return false;
    }

    protected int getExecutionChance() {
        return executionChance;
    }

    static int toLegacyExecutionChance(int modernInterval) {
        // Modern halves delays for non-every-tick goals and evaluates new goals every two ticks. Legacy evaluates
        // every three ticks, so translate the resulting wall-clock interval into legacy scheduler polls.
        int modernEffectiveTicks = ((modernInterval + 1) / 2) * 2;
        return Math.max(1, Math.round((float) modernEffectiveTicks / LEGACY_GOAL_SELECTOR_INTERVAL));
    }
}
