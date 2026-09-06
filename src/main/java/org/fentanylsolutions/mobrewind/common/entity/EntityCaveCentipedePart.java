package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Non-saving, non-ticking hitbox owned by exactly one head; all damage/interaction routes through that head. */
public final class EntityCaveCentipedePart extends EntityDragonPart {

    private final EntityCaveCentipede head;
    private final int index;
    private final double[] candidateHeights = new double[48];

    EntityCaveCentipedePart(EntityCaveCentipede head, int index) {
        super(head, "centipede_" + index, .9F, .9F);
        this.head = head;
        this.index = index;
    }

    public EntityCaveCentipede getParent() {
        return head;
    }

    public int getBodyIndex() {
        return index;
    }

    public boolean isActive() {
        return index < head.getSegmentCount();
    }

    public boolean isTail() {
        return index == head.getSegmentCount() - 1;
    }

    @Override
    public boolean canBeCollidedWith() {
        return isActive() && head.isEntityAlive();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return isActive() && super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        return isActive() && head.interactFirst(player);
    }

    @Override
    public boolean isEntityEqual(Entity other) {
        return other == head || other == this
            || other instanceof EntityCaveCentipedePart && ((EntityCaveCentipedePart) other).head == head;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.CAVE_CENTIPEDE_SPAWN_EGG);
    }

    private AxisAlignedBB at(double x, double y, double z) {
        return AxisAlignedBB.getBoundingBox(x - .45, y + .001, z - .45, x + .45, y + .9, z + .45);
    }

    double findGroundHeight(double x, double parentY, double z) {
        AxisAlignedBB column = AxisAlignedBB
            .getBoundingBox(x - .45, parentY - 3, z - .45, x + .45, parentY + 3.9, z + .45);
        List<AxisAlignedBB> blocks = worldObj.func_147461_a(column);
        // World reuses its collision-list instance. A nested query while iterating it invalidates the iterator.
        int candidates = 0;
        for (AxisAlignedBB block : blocks)
            if (candidates < candidateHeights.length) candidateHeights[candidates++] = block.maxY;
        double best = Double.NaN, bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < candidates; i++) {
            double y = candidateHeights[i];
            if (y < parentY - 3 || y > parentY + 3 || Math.abs(y - parentY) >= bestDistance) continue;
            if (worldObj.func_147461_a(at(x, y, z))
                .isEmpty()) {
                best = y;
                bestDistance = Math.abs(y - parentY);
            }
        }
        return Double.isNaN(best) ? parentY : best;
    }

    void placeCollisionSafe(double x, double y, double z, Entity parent, boolean reset) {
        if (!worldObj.func_147461_a(at(x, y, z))
            .isEmpty()) {
            // Tight corners collapse toward the preceding safe hitbox instead of embedding in terrain.
            for (int step = 1; step <= 4; step++) {
                double f = step * .25, tx = x + (parent.posX - x) * f, ty = y + (parent.posY - y) * f,
                    tz = z + (parent.posZ - z) * f;
                if (worldObj.func_147461_a(at(tx, ty, tz))
                    .isEmpty()) {
                    x = tx;
                    y = ty;
                    z = tz;
                    break;
                }
            }
        }
        if (reset) {
            setPosition(x, y, z);
            return;
        }
        // Ground-following segments may step like their head, but never sweep through a wall.
        double top = Math.max(posY, y);
        AxisAlignedBB lifted = at(posX, top, posZ).addCoord(x - posX, 0, z - posZ);
        if (worldObj.func_147461_a(lifted)
            .isEmpty()
            && worldObj.func_147461_a(at(x, y, z))
                .isEmpty()) {
            setPosition(x, y, z);
            return;
        }
        if (getDistanceSqToEntity(parent) > 2.25 && worldObj.func_147461_a(at(parent.posX, parent.posY, parent.posZ))
            .isEmpty()) setPosition(parent.posX, parent.posY, parent.posZ);
    }
}
