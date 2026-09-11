package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Transient native multipart ID; damage and ranged pressure belong to the adult, never to a client payload. */
public final class EntityColossoteusPart extends EntityDragonPart {

    private final EntityColossoteus parent;
    private boolean active;

    EntityColossoteusPart(EntityColossoteus parent, String bone) {
        super(parent, bone, 1, 1);
        this.parent = parent;
    }

    public EntityColossoteus getParent() {
        return parent;
    }

    void place(double[] b) {
        active = b != null && Double.isFinite(b[0]) && Double.isFinite(b[5]);
        if (!active) {
            setPosition(parent.posX, parent.posY, parent.posZ);
            return;
        }
        double oldX = posX, oldY = posY, oldZ = posZ;
        // Small latency/float tolerance, not a huge empty box around the entire fish.
        double pad = .25;
        width = (float) Math.max(b[3] - b[0] + pad * 2, b[5] - b[2] + pad * 2);
        height = (float) (b[4] - b[1] + pad * 2);
        setPosition(parent.posX + (b[0] + b[3]) / 2, parent.posY + b[1] - pad, parent.posZ + (b[2] + b[5]) / 2);
        boundingBox.setBounds(
            parent.posX + b[0] - pad,
            parent.posY + b[1] - pad,
            parent.posZ + b[2] - pad,
            parent.posX + b[3] + pad,
            parent.posY + b[4] + pad,
            parent.posZ + b[5] + pad);
        prevPosX = lastTickPosX = ticksExisted == 0 ? posX : oldX;
        prevPosY = lastTickPosY = ticksExisted == 0 ? posY : oldY;
        prevPosZ = lastTickPosZ = ticksExisted == 0 ? posZ : oldZ;
        ticksExisted++;
    }

    @Override
    public boolean canBeCollidedWith() {
        return active && parent.isEntityAlive();
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        return parent.interactFirst(player);
    }

    @Override
    public boolean isEntityEqual(Entity other) {
        return other == this || other == parent
            || other instanceof EntityColossoteusPart && ((EntityColossoteusPart) other).parent == parent;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.COLOSSOTEUS_SPAWN_EGG);
    }
}
