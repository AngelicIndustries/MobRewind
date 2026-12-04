/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;

import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.entity.nav.NavProfile;

/**
 * Alex's Mobs' {@code FlyingAITargetDroppedItems}, which its birds share: an item more than eight blocks off, or any
 * while it flies, it flies to, 1.8 blocks over it until within five across and a block up while it can't see it;
 * within two blocks it pecks at it. It leaves items be while it has a live target.
 */
public class FlyingAITargetDroppedItems<E extends EntityCreature & FlyingAITargetDroppedItems.Flyer>
    extends CreatureAITargetItems<E> {

    /** Alex's Mobs' {@code ITargetsDroppedItems} with the flying parts this goal uses. */
    public interface Flyer extends TargetsDroppedItems {

        boolean isFlying();

        void setFlying(boolean flying);

        void peck();

        /** Set while it goes for an item, which keeps its wandering from taking over. */
        void setItemFlag(boolean flag);
    }

    private final double speed;

    public FlyingAITargetDroppedItems(String path, NavProfile nav, int tickThreshold, int radius, double speed) {
        super(path, nav, 1, tickThreshold, radius, item -> true, mob -> mob);
        this.speed = speed;
    }

    private boolean noTarget() {
        EntityLivingBase target = mob.getAttackTarget();
        return target == null || !target.isEntityAlive();
    }

    @Override
    public boolean canUse() {
        return super.canUse() && noTarget();
    }

    @Override
    public boolean canContinueToUse() {
        return super.canContinueToUse() && noTarget();
    }

    @Override
    public void stop() {
        super.stop();
        mob.setItemFlag(false);
    }

    @Override
    public void tick() {
        super.tick();
        if (targetEntity == null) return;
        mob.setItemFlag(true);
        float distance = mob.getDistanceToEntity(targetEntity);
        if (distance < 2) {
            moveControl().setWantedPosition(targetEntity.posX, targetEntity.posY, targetEntity.posZ, speed);
            mob.peck();
        }
        if (distance <= 8 && !mob.isFlying()) {
            navigation().moveTo(targetEntity.posX, targetEntity.posY, targetEntity.posZ, speed);
            return;
        }
        double dx = mob.posX - targetEntity.posX, dz = mob.posZ - targetEntity.posZ;
        double y = !mob.canEntityBeSeen(targetEntity) ? mob.posY + 1
            : targetEntity.posY + (Math.sqrt(dx * dx + dz * dz) < 5 ? 0 : 1.8);
        mob.setFlying(true);
        navigation().moveTo(targetEntity.posX, y, targetEntity.posZ, speed);
    }
}
