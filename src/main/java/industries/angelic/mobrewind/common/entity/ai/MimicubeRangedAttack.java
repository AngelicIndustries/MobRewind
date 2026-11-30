/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.EnumDifficulty;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.mimicube.MimicubeRegistry;
import industries.angelic.mobrewind.common.entity.EntityMimicube;

/**
 * Alex's Mobs' {@code MimiCubeAIRangedAttack}: with a bow or crossbow copied from its attacker, the mimicube walks
 * into range of its target, strafes about it facing it and draws and shoots. It runs every other tick, as modern goals
 * tick, but for its draw, which counts every tick. A mob can't use an item in 1.7.10, so it counts its own draw.
 */
public final class MimicubeRangedAttack extends ModernGoal<EntityMimicube> {

    private final double speed;
    private final float maxDistance;
    private int attackTime = -1;
    private int seeTime;
    private int strafingTime = -1;
    private int crossbowCooldown;
    private int drawTicks;
    private boolean drawing;
    private boolean strafingClockwise;
    private boolean strafingBackwards;
    private boolean odd;

    public MimicubeRangedAttack(String path, NavProfile nav, double speed, float maxDistance) {
        super(path, nav);
        this.speed = speed;
        this.maxDistance = maxDistance * maxDistance;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.getAttackTarget() != null && mob.shouldShoot();
    }

    @Override
    public boolean canContinueToUse() {
        return (canUse() || navigation().isInProgress()) && mob.shouldShoot();
    }

    @Override
    public void stop() {
        seeTime = 0;
        attackTime = -1;
        drawing = false;
        drawTicks = 0;
        navigation().stop();
    }

    @Override
    public void tick() {
        EntityLivingBase target = mob.getAttackTarget();
        if (target == null) {
            return;
        }
        if (drawing) {
            drawTicks++;
        }
        odd = !odd;
        double distance = mob.getDistanceSqToEntity(target);
        boolean visible = mob.getEntitySenses()
            .canSee(target);
        lookControl().setLookAt(target, 30.0F, 30.0F);
        if (!odd) {
            return;
        }
        count(target, distance, visible);
        // A modern strafe lasts a tick and modern goals tick every other one, so it strafes every other tick.
        if (strafingTime > -1) {
            moveControl().strafe(strafingBackwards ? -0.5F : 0.5F, strafingClockwise ? 0.5F : -0.5F, target);
        }
    }

    private void count(EntityLivingBase target, double distance, boolean visible) {
        if (crossbowCooldown > 0) {
            --crossbowCooldown;
        }
        if (visible != seeTime > 0) {
            seeTime = 0;
        }
        seeTime += visible ? 1 : -1;
        if (distance <= maxDistance && seeTime >= 20) {
            navigation().stop();
            ++strafingTime;
        } else {
            navigation().moveTo(target, speed);
            strafingTime = -1;
        }
        if (strafingTime >= 20) {
            if (random().nextFloat() < 0.3F) {
                strafingClockwise = !strafingClockwise;
            }
            if (random().nextFloat() < 0.3F) {
                strafingBackwards = !strafingBackwards;
            }
            strafingTime = 0;
        }
        if (strafingTime > -1) {
            if (distance > maxDistance * 0.75F) {
                strafingBackwards = false;
            } else if (distance < maxDistance * 0.25F) {
                strafingBackwards = true;
            }
        }
        MimicubeRegistry.RangedWeapon weapon = MimicubeRegistry.weapon(mob.getHeldItem());
        if (weapon == null) {
            return;
        }
        boolean crossbow = weapon.isCrossbow();
        if (!drawing && !crossbow) {
            if (--attackTime <= 0 && seeTime >= -60) {
                drawing = true;
                drawTicks = 0;
            }
        } else if (!visible && seeTime < -60) {
            drawing = false;
            drawTicks = 0;
        } else if (visible && (drawTicks >= 20 || crossbow && crossbowCooldown == 0)) {
            // BowItem.getPowerForTime
            float power = drawTicks / 20.0F;
            power = Math.min(1.0F, (power * power + power * 2.0F) / 3.0F);
            drawing = false;
            drawTicks = 0;
            weapon.shoot(mob, target, power);
            attackTime = mob.worldObj.difficultySetting == EnumDifficulty.HARD ? 10 : 30;
            crossbowCooldown = 20;
        }
    }
}
