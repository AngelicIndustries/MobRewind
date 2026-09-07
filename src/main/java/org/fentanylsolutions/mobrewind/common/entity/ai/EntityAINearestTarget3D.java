/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAITarget;

/** 1.7 nearest-target goal whose search volume uses the full follow range vertically as well as horizontally. */
public class EntityAINearestTarget3D extends EntityAITarget {

    private final Class<? extends Entity> targetClass;
    private final int targetChance;
    private final IEntitySelector selector;
    private EntityLivingBase target;

    public EntityAINearestTarget3D(EntityCreature owner, Class<? extends Entity> targetClass, int chance,
        boolean checkSight, boolean nearbyOnly, IEntitySelector selector) {
        super(owner, checkSight, nearbyOnly);
        this.targetClass = targetClass;
        targetChance = chance;
        this.selector = selector;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (targetChance > 0 && taskOwner.getRNG()
            .nextInt(targetChance) != 0) return false;
        double range = getTargetDistance();
        @SuppressWarnings({ "rawtypes", "unchecked" })
        List<Entity> entities = (List) taskOwner.worldObj.selectEntitiesWithinAABB(
            targetClass,
            getTargetableArea(range),
            candidate -> candidate instanceof EntityLivingBase
                && (selector == null || selector.isEntityApplicable(candidate))
                && isSuitableTarget((EntityLivingBase) candidate, false));
        if (entities.isEmpty()) return false;
        Collections.sort(entities, Comparator.comparingDouble(taskOwner::getDistanceSqToEntity));
        target = (EntityLivingBase) entities.get(0);
        return true;
    }

    @Override
    public void startExecuting() {
        taskOwner.setAttackTarget(target);
        super.startExecuting();
    }

    protected net.minecraft.util.AxisAlignedBB getTargetableArea(double range) {
        return taskOwner.boundingBox.expand(range, range, range);
    }
}
