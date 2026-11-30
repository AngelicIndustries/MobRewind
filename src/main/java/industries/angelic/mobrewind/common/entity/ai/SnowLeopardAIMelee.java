/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.entity.EntitySnowLeopard;

/**
 * Alex's Mobs' {@code SnowLeopardAIMelee}: a target close by gets clawed; one further off gets stalked. The leopard
 * sneaks to a vantage point at least 7 blocks past its target, high ground first, then leaps at it from within 3
 * blocks of the spot, again every 10 to 19 ticks until a leap lands within 3 blocks for two and a half times its
 * damage. A player who hurt it is stalked only from beyond 10 blocks, anything else from beyond 4.
 */
public final class SnowLeopardAIMelee extends ModernGoal<EntitySnowLeopard> {

    private EntityLivingBase target;
    private boolean secondPartOfLeap;
    private Vec3 leapPos;
    private int jumpCooldown;
    private boolean stalk;

    public SnowLeopardAIMelee(String path, NavProfile nav) {
        super(path, nav);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        EntityLivingBase found = mob.getAttackTarget();
        return found != null && !mob.isSleeping()
            && !mob.isSitting()
            && (found.isEntityAlive() || found instanceof EntityPlayer)
            && !mob.isChild();
    }

    @Override
    public void start() {
        target = mob.getAttackTarget();
        double distance = mob.getDistanceToEntity(target);
        stalk = target instanceof EntityPlayer && mob.getAITarget() == target ? distance > 10 : distance > 4;
        secondPartOfLeap = false;
    }

    @Override
    public void stop() {
        secondPartOfLeap = false;
        stalk = false;
        leapPos = null;
        jumpCooldown = 0;
        mob.setTackling(false);
        mob.setSlSneaking(false);
        navigation().stop();
    }

    @Override
    public void tick() {
        target = mob.getAttackTarget();
        if (target == null) {
            return;
        }
        if (jumpCooldown > 0) {
            --jumpCooldown;
        }
        if (!stalk) {
            mob.setSlSneaking(false);
            navigation().moveTo(target, 1.0D);
            if (mob.inClawReach(target) && mob.getAnimation() == IAnimatedEntity.NO_ANIMATION) {
                // Starts a claw, which lands partway through its animation; Alex's Mobs swings from 3 blocks, out of
                // reach of some.
                mob.attackEntityAsMob(target);
            }
            return;
        }
        if (secondPartOfLeap) {
            mob.setTackling(!mob.onGround);
            // Faces its prey through the leap.
            moveControl().strafe(0.0F, 0.0F, target);
            if (mob.getDistanceToEntity(target) < 3.0F && mob.getEntitySenses()
                .canSee(target)) {
                mob.pounce(target);
                stalk = false;
                secondPartOfLeap = false;
            } else if (mob.onGround && jumpCooldown == 0) {
                mob.setSlSneaking(false);
                jumpCooldown = 10 + random().nextInt(10);
                double[] leap = mob.leapToward(target);
                if (leap != null) {
                    moveControl().launch(leap[0], leap[1], leap[2]);
                }
            }
        } else if (leapPos != null && target.getDistanceSq(leapPos.xCoord, leapPos.yCoord, leapPos.zCoord) <= 250.0D) {
            mob.setSlSneaking(true);
            navigation().moveTo(leapPos.xCoord, leapPos.yCoord, leapPos.zCoord, 1.0D);
            if (mob.getDistanceSq(leapPos.xCoord, leapPos.yCoord, leapPos.zCoord) < 9.0D && mob.getEntitySenses()
                .canSee(target)) {
                secondPartOfLeap = true;
                navigation().stop();
            }
        } else {
            Vec3 far = farPoint(50.0D);
            leapPos = far != null ? far
                : RandomPos.towards(mob, navProfile(), 10, 10, RandomPos.Where.LAND, target.posX, target.posZ);
        }
    }

    /**
     * {@code calculateFarPoint}: of ten spots up to 8 blocks across around the target, on the far side of it from the
     * leopard, the highest more than {@code minDistanceSq} from the target that the leopard can stand on.
     */
    private Vec3 farPoint(double minDistanceSq) {
        Vec3 best = null;
        double ahead = Math.atan2(target.posZ - mob.posZ, target.posX - mob.posX);
        for (int i = 0; i < 10; ++i) {
            double angle = ahead + (2.0D * random().nextDouble() - 1.0D) * Math.PI / 2.0D;
            double reach = Math.sqrt(random().nextDouble()) * Math.sqrt(2.0D) * 8.0D;
            double dx = Math.cos(angle) * reach;
            double dz = Math.sin(angle) * reach;
            if (Math.abs(dx) > 8.0D || Math.abs(dz) > 8.0D) {
                continue;
            }
            Vec3 spot = RandomPos.settle(
                mob,
                navProfile(),
                target.posX + dx,
                target.posY + random().nextInt(7) - 3,
                target.posZ + dz,
                3,
                RandomPos.Where.LAND);
            if (spot != null && target.getDistanceSq(spot.xCoord, spot.yCoord, spot.zCoord) > minDistanceSq
                && (best == null || spot.yCoord > best.yCoord)) {
                best = spot;
            }
        }
        return best;
    }
}
