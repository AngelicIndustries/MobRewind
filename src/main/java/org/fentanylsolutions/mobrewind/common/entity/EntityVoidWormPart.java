/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

/**
 * Tracked living hitbox with genuine Forge damage hooks and vanilla hurt/health packets. Its state is saved once,
 * inside the owning head's ledger; it cannot independently resurrect, reattach by stale UUID, or create segments.
 */
public final class EntityVoidWormPart extends EntityLiving implements IVoidWormEntity, IModernKnockbackEntity {

    private EntityVoidWorm owner;
    private VoidWormChain.Node node;
    private boolean hurting, projecting, deathCanceled;
    public float prevWormAngle;
    private float sampledWormAngle;
    private boolean hasSampledWormAngle;

    public EntityVoidWormPart(World world) {
        super(world);
        setSize(1.2F, 1.35F);
        isImmuneToFire = true;
        noClip = true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.15);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, 0);
        dataWatcher.addObject(21, 0);
        dataWatcher.addObject(22, 1F);
        dataWatcher.addObject(23, (byte) 0);
        dataWatcher.addObject(24, 0F);
        dataWatcher.addObject(25, 0);
        dataWatcher.addObject(26, 0);
        dataWatcher.addObject(27, 0);
    }

    void bind(EntityVoidWorm head, VoidWormChain.Node state, int index) {
        owner = head;
        node = state;
        dataWatcher.updateObject(20, head.getEntityId());
        dataWatcher.updateObject(21, index);
        project();
        parentVisual(head.hurtTime, head.deathTime);
    }

    boolean belongsTo(EntityVoidWorm head, VoidWormChain.Node state) {
        return !isDead && owner == head && node == state;
    }

    public EntityVoidWorm getWorm() {
        if (!worldObj.isRemote) return validOwner() ? owner : null;
        Entity e = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(20));
        return e instanceof EntityVoidWorm ? (EntityVoidWorm) e : null;
    }

    private boolean validOwner() {
        return !isDead && owner != null
            && !owner.isDead
            && owner.worldObj == worldObj
            && worldObj.getEntityByID(owner.getEntityId()) == owner
            && worldObj.getEntityByID(getEntityId()) == this
            && owner.owns(node)
            && owner.getSegment(getBodyIndex()) == this;
    }

    public int getBodyIndex() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public float getWormScale() {
        return dataWatcher.getWatchableObjectFloat(22);
    }

    public boolean isTail() {
        return (dataWatcher.getWatchableObjectByte(23) & 1) != 0;
    }

    private boolean detached() {
        return (dataWatcher.getWatchableObjectByte(23) & 2) != 0;
    }

    void detachDeath() {
        dataWatcher.updateObject(23, (byte) (dataWatcher.getWatchableObjectByte(23) | 2));
        dataWatcher.updateObject(20, 0);
        owner = null;
        node = null;
        deathTime = 0;
    }

    void parentVisual(int hurt, int dying) {
        hurtTime = Math.max(hurtTime, hurt);
        inheritDeathVisual(dying);
        dataWatcher.updateObject(26, hurtTime);
        dataWatcher.updateObject(27, dying);
    }

    private void inheritDeathVisual(int dying) {
        // A pending cut can lend its death pose to healthy descendants. Rebinding to a living head
        // must also copy zero: otherwise they stay red and rotated sideways forever after a split.
        // A genuinely dying segment still owns its pending-cut/detached death animation.
        deathTime = inheritedDeathTime(deathTime, dying, getHealth() > 0);
    }

    static int inheritedDeathTime(int current, int parent, boolean alive) {
        return alive ? parent : Math.max(current, parent);
    }

    public float getWormAngle() {
        return dataWatcher.getWatchableObjectFloat(24);
    }

    public float getWormAngle(float partialTick) {
        float angle = getWormAngle();
        return hasSampledWormAngle ? prevWormAngle + (angle - prevWormAngle) * partialTick : angle;
    }

    public int getPortalTicks() {
        return dataWatcher.getWatchableObjectInt(25);
    }

    public boolean isHurt() {
        return getHealth() <= 5;
    }

    void project() {
        if (node == null) return;
        projecting = true;
        try {
            dataWatcher.updateObject(22, node.scale());
            dataWatcher.updateObject(23, (byte) (node.tail() ? 1 : 0));
            dataWatcher.updateObject(24, node.bank);
            dataWatcher.updateObject(25, node.portalTicks);
            super.setHealth(node.health());
            resize();
            setPosition(node.x, node.y, node.z);
            rotationYaw = renderYawOffset = rotationYawHead = node.yaw;
            rotationPitch = node.pitch;
            motionX = motionY = motionZ = 0;
        } finally {
            projecting = false;
        }
    }

    private void resize() {
        float scale = getWormScale() + .5F;
        float w = (isTail() ? 1.6F : 1.2F) * scale, h = (isTail() ? 2 : 1.35F) * scale;
        if (width != w || height != h) {
            double x = posX, y = posY, z = posZ;
            setSize(w, h);
            setPosition(x, y, z);
        }
    }

    @Override
    public void setHealth(float health) {
        super.setHealth(health);
        if (!projecting && !worldObj.isRemote && validOwner()) owner.recordHealth(node, getHealth());
    }

    @Override
    public void onUpdate() {
        if (!worldObj.isRemote && !detached() && !validOwner()) {
            setDead();
            return;
        }
        prevWormAngle = hasSampledWormAngle ? sampledWormAngle : getWormAngle();
        sampledWormAngle = getWormAngle();
        hasSampledWormAngle = true;
        noClip = true;
        super.onUpdate();
        if (worldObj.isRemote && !detached()) {
            hurtTime = Math.max(hurtTime, dataWatcher.getWatchableObjectInt(26));
            inheritDeathVisual(dataWatcher.getWatchableObjectInt(27));
        }
        resize();
        fallDistance = 0;
        motionX = motionY = motionZ = 0;
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {}

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        motionX = motionY = motionZ = 0;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return 0;
    }

    @Override
    protected void collideWithNearbyEntities() {}

    @Override
    public void applyEntityCollision(Entity other) {}

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead && getHealth() > 0 && getPortalTicks() <= 0;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (worldObj.isRemote || hurting
            || !validOwner()
            || !owner.isEntityAlive()
            || owner.isEntityInvulnerable()
            || getPortalTicks() > 0
            || node.severed
            || EntityVoidWorm.environmentalDamage(source)) return false;
        hurting = true;
        deathCanceled = false;
        float health = getHealth();
        try {
            boolean hit = super.attackEntityFrom(source, amount);
            if (deathCanceled && getHealth() <= 0) setHealth(Math.max(1, health));
            if (hit && getHealth() < health && validOwner()) owner.playPartHurt();
            return hit;
        } finally {
            hurting = false;
        }
    }

    @Override
    public void onDeath(DamageSource source) {
        if (worldObj.isRemote || !validOwner() || node.severed) return;
        if (ForgeHooks.onLivingDeath(this, source)) {
            deathCanceled = true;
            return;
        }
        if (!validOwner() || getHealth() > 0) return;
        owner.sever(node);
        worldObj.setEntityState(this, (byte) 3);
    }

    @Override
    protected void onDeathUpdate() {
        if (detached()) {
            if (++deathTime >= 20) {
                org.fentanylsolutions.mobrewind.MobRewind.proxy.voidWormParticles(this, true);
                setDead();
            }
            return;
        }
        if (!worldObj.isRemote && validOwner() && !node.severed) {
            deathCanceled = false;
            onDeath(DamageSource.generic);
            if (deathCanceled && getHealth() <= 0) setHealth(1);
        }
        // The head owns the pending cut and its accepted split transaction; a denied split is not lost after20ticks.
        deathTime = Math.min(19, deathTime + 1);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double delta, boolean ground) {
        fallDistance = 0;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound n) {
        return false;
    }

    @Override
    public boolean writeMountToNBT(NBTTagCompound n) {
        return false;
    }

    @Override
    protected boolean interact(EntityPlayer player) {
        EntityVoidWorm head = getWorm();
        return head != null && head.interactFirst(player);
    }

    @Override
    public boolean allowLeashing() {
        return false;
    }

    @Override
    public void knockBack(Entity attacker, float amount, double x, double z) {}

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        EntityVoidWorm head = getWorm();
        return head == null ? null : head.getPickedResult(target);
    }
}
