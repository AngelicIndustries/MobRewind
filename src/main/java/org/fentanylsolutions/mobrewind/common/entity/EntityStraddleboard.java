/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.straddler.StraddlerEvent;
import org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

/** Server-authoritative standing lava board. Clients interpolate even when locally ridden. */
public final class EntityStraddleboard extends Entity {

    private int steps, removeIn = 5, jumpFor, chargeTicks, retryDrop;
    private double targetX, targetY, targetZ;
    private float targetYaw, targetPitch;
    private boolean breaking, placingReturn, charging;
    private float boardForwards;
    private UUID returnPlayer;
    public float prevBoardRot;

    public EntityStraddleboard(World world) {
        super(world);
        setSize(1.5F, .35F);
        isImmuneToFire = true;
        preventEntitySpawning = true;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, new ItemStack(ModItems.STRADDLEBOARD));
        dataWatcher.addObject(21, 0xADC3D7);
        dataWatcher.addObject(22, (byte) 1);
        dataWatcher.addObject(23, 0F);
        dataWatcher.addObject(24, (byte) 0);
    }

    public ItemStack getItemStack() {
        return dataWatcher.getWatchableObjectItemStack(20);
    }

    public void setItemStack(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.stackSize = 1;
        dataWatcher.updateObject(20, copy);
    }

    public boolean isDefaultColor() {
        return dataWatcher.getWatchableObjectByte(22) != 0;
    }

    public void setDefaultColor(boolean v) {
        dataWatcher.updateObject(22, (byte) (v ? 1 : 0));
    }

    public int getColor() {
        return isDefaultColor() ? 0xADC3D7 : dataWatcher.getWatchableObjectInt(21) & 0xFFFFFF;
    }

    public void setColor(int value) {
        dataWatcher.updateObject(21, value & 0xFFFFFF);
    }

    public float getBoardRot() {
        return dataWatcher.getWatchableObjectFloat(23);
    }

    public void setBoardRot(float v) {
        dataWatcher.updateObject(23, Float.isFinite(v) ? MathHelper.clamp_float(v, -50, 50) : 0);
    }

    public boolean isRemoveLogic() {
        return isDead || dataWatcher.getWatchableObjectByte(24) != 0;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public double getMountedYOffset() {
        return .5;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isRemoveLogic();
    }

    @Override
    public boolean canBePushed() {
        return !isRemoveLogic();
    }

    @Override
    public AxisAlignedBB getBoundingBox() {
        return boundingBox;
    }

    @Override
    public AxisAlignedBB getCollisionBox(Entity e) {
        return e == riddenByEntity || isRemoveLogic() ? null : e.boundingBox;
    }

    @Override
    public boolean isBurning() {
        return false;
    }

    @Override
    public boolean handleWaterMovement() {
        inWater = worldObj.handleMaterialAcceleration(boundingBox.contract(.001, .001, .001), Material.water, this);
        return inWater;
    }

    @Override
    public boolean handleLavaMovement() {
        return StraddlerLiquids.depth(this, Material.lava) > 0;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (worldObj.isRemote) return true;
        if (breaking || isRemoveLogic()
            || isEntityInvulnerable()
            || source.isFireDamage()
            || !Float.isFinite(amount)
            || amount <= 0) return false;
        breaking = true;
        try {
            EntityPlayer player = source.getEntity() instanceof EntityPlayer ? (EntityPlayer) source.getEntity() : null;
            if (MinecraftForge.EVENT_BUS.post(new StraddlerEvent(StraddlerEvent.Kind.BOARD_BREAK, this, player))
                || isRemoveLogic()) return false;
            dataWatcher.updateObject(24, (byte) 1);
            removeIn = 5;
            setBeenAttacked();
            return true;
        } finally {
            breaking = false;
        }
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        if (player.isSneaking() || isRemoveLogic() || riddenByEntity != null || player.ridingEntity != null)
            return false;
        if (worldObj.isRemote) return true;
        if (breaking) return false;
        breaking = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new StraddlerEvent(StraddlerEvent.Kind.BOARD_MOUNT, this, player))
                || isRemoveLogic()
                || riddenByEntity != null
                || player.ridingEntity != null
                || !player.isEntityAlive()
                || player.worldObj != worldObj
                || player.getDistanceSqToEntity(this) > 36) return false;
            player.mountEntity(this);
            returnPlayer = player.getUniqueID();
            return player.ridingEntity == this;
        } finally {
            breaking = false;
        }
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int count) {
        targetX = x;
        targetY = y;
        targetZ = z;
        targetYaw = yaw;
        targetPitch = pitch;
        steps = Math.max(1, count);
    }

    public boolean canJump() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY - .05),
            z = MathHelper.floor_double(posZ);
        return worldObj.blockExists(x, y, z) && worldObj.getBlock(x, y, z)
            .getMaterial() == Material.lava
            && worldObj.getBlock(x, MathHelper.floor_double(posY + .4), z)
                .getMaterial() != Material.lava;
    }

    public void jumpInput(EntityPlayer player, boolean pressed) {
        if (worldObj.isRemote || player != riddenByEntity || player.ridingEntity != this || isRemoveLogic()) return;
        if (pressed) {
            if (!charging) {
                charging = true;
                chargeTicks = 0;
            }
        } else if (charging) {
            charging = false;
            handleStartJump(chargeStrength(chargeTicks));
            chargeTicks = 0;
        }
    }

    public static int chargeStrength(int heldTicks) {
        int ticks = MathHelper.clamp_int(heldTicks, 0, 200);
        return MathHelper.clamp_int((int) ((ticks < 10 ? ticks * .1F : .8F + 2F / (ticks - 9) * .1F) * 100), 0, 100);
    }

    public void handleStartJump(int charge) {
        if (!worldObj.isRemote && canJump() && !isRemoveLogic())
            jumpFor = 5 + (int) (MathHelper.clamp_int(charge, 0, 100)
                * (.075F + StraddleEnchantments.level(StraddleEnchantments.JUMP, getItemStack()) * .05F));
    }

    public boolean shouldSerpentFriend() {
        return StraddleEnchantments.level(StraddleEnchantments.SERPENTFRIEND, getItemStack()) > 0;
    }

    @Override
    public void onUpdate() {
        prevBoardRot = getBoardRot();
        super.onUpdate();
        if (worldObj.isRemote) {
            if (steps > 0) {
                setPosition(
                    posX + (targetX - posX) / steps,
                    posY + (targetY - posY) / steps,
                    posZ + (targetZ - posZ) / steps);
                rotationYaw += MathHelper.wrapAngleTo180_float(targetYaw - rotationYaw) / steps;
                rotationPitch += (targetPitch - rotationPitch) / steps;
                steps--;
            }
            return;
        }
        if (!Double.isFinite(posX + posY + posZ + motionX + motionY + motionZ)) {
            motionX = motionY = motionZ = 0;
            return;
        }
        if (charging) chargeTicks = Math.min(200, chargeTicks + 1);
        if (jumpFor > 0) jumpFor--;
        if (isRemoveLogic()) {
            setBoardRot((float) Math.sin(--removeIn * .3F * Math.PI) * 50);
            dismount();
            if (removeIn <= 0 && retryDrop-- <= 0) {
                retryDrop = 20;
                returnItem();
            }
            return;
        }
        EntityPlayer rider = riddenByEntity instanceof EntityPlayer ? (EntityPlayer) riddenByEntity : null;
        if (rider == null) {
            boardForwards = 0;
            charging = false;
            chargeTicks = 0;
        }
        float slow = isInWater() || onGround ? .05F : .98F;
        double yaw = Math.toRadians(rotationYaw), advance = Math.min(boardForwards, 1);
        motionX = motionX * .975F - Math.sin(yaw) * advance;
        motionZ = motionZ * .975F + Math.cos(yaw) * advance;
        double gravity = canJump() ? 0 : handleLavaMovement() ? .1 : -1;
        if (jumpFor > 0) gravity += 2 * (jumpFor < 5 ? jumpFor / 5F : 1F);
        motionY = gravity;
        if (worldObj.checkChunksExist(
            MathHelper.floor_double(Math.min(posX, posX + motionX) - 1),
            0,
            MathHelper.floor_double(Math.min(posZ, posZ + motionZ) - 1),
            MathHelper.floor_double(Math.max(posX, posX + motionX) + 1),
            255,
            MathHelper.floor_double(Math.max(posZ, posZ + motionZ) + 1))) moveEntity(motionX, motionY, motionZ);
        else motionX = motionY = motionZ = 0;
        motionX *= slow;
        motionY *= slow;
        motionZ *= slow;
        velocityChanged = true;
        float pitch = MathHelper.clamp_float((float) (-motionY * .5 * 180 / Math.PI), -55, 55);
        rotationPitch += MathHelper.clamp_float(pitch - rotationPitch, -5, 5);
        if (rider != null) {
            returnPlayer = rider.getUniqueID();
            rider.extinguish();
            if (ticksExisted % 50 == 0 && StraddleEnchantments.level(StraddleEnchantments.LAVAWAX, getItemStack()) > 0)
                rider.addPotionEffect(new PotionEffect(Potion.fireResistance.id, 100, 0, true));
            float oldYaw = rotationYaw;
            rotationYaw += MathHelper
                .clamp_float(MathHelper.wrapAngleTo180_float(rider.rotationYaw - rotationYaw), -6, 6);
            float turn = MathHelper.wrapAngleTo180_float(oldYaw - rotationYaw);
            float desired = Math.abs(turn) > 3 ? getBoardRot() + Math.signum(turn) * 10
                : getBoardRot() - MathHelper.clamp_float(getBoardRot(), -5, 5);
            desired = MathHelper.clamp_float(desired, -25, 25);
            setBoardRot(getBoardRot() + MathHelper.clamp_float(desired - getBoardRot(), -5, 5));
            boardForwards = Math.max(0, Math.min(1, rider.moveForward)) * .115F;
            if (rider.isSneaking() || !rider.isEntityAlive()) dismount();
            else {
                updateRiderPosition();
                if (rider.isEntityInsideOpaqueBlock()) {
                    dismount();
                    attackEntityFrom(DamageSource.generic, 100);
                }
            }
        }
        if (MobRewind.isDebugMode() && MobConfig.debugStraddler && ticksExisted % 10 == 0) MobRewind.LOG.info(
            "[BOARDTRACE17] id={} pos={},{},{} motion={},{},{} yaw={} rider={} jump={} forward={}",
            getEntityId(),
            posX,
            posY,
            posZ,
            motionX,
            motionY,
            motionZ,
            rotationYaw,
            rider == null ? -1 : rider.getEntityId(),
            jumpFor,
            rider == null ? 0 : rider.moveForward);
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity != null) riddenByEntity.setPosition(posX, posY + .5 + riddenByEntity.yOffset, posZ);
    }

    private void dismount() {
        Entity e = riddenByEntity;
        if (e == null) return;
        e.mountEntity(null);
        boardForwards = 0;
        charging = false;
        chargeTicks = 0;
        // Source vertical escape, checked against the full passenger volume before applying it.
        for (int y = 2; y <= 4; y++) {
            AxisAlignedBB box = e.boundingBox.copy()
                .offset(posX - e.posX, posY + y - e.boundingBox.minY, posZ - e.posZ);
            if (worldObj.getCollidingBoundingBoxes(e, box)
                .isEmpty()) {
                if (e instanceof net.minecraft.entity.EntityLivingBase)
                    ((net.minecraft.entity.EntityLivingBase) e).setPositionAndUpdate(posX, posY + y + e.yOffset, posZ);
                else e.setPosition(posX, posY + y + e.yOffset, posZ);
                break;
            }
        }
    }

    private void returnItem() {
        if (placingReturn || isDead) return;
        placingReturn = true;
        try {
            ItemStack stack = getItemStack().copy();
            stack.stackSize = 1;
            if (StraddleEnchantments.level(StraddleEnchantments.RETURN, stack) > 0 && returnPlayer != null)
                for (Object o : worldObj.playerEntities) {
                    EntityPlayer p = (EntityPlayer) o;
                    if (p.isEntityAlive() && returnPlayer.equals(p.getUniqueID())
                        && p.inventory.addItemStackToInventory(stack)) {
                        setDead();
                        return;
                    }
                }
            net.minecraft.entity.item.EntityItem drop = new net.minecraft.entity.item.EntityItem(
                worldObj,
                posX,
                posY + .125,
                posZ,
                stack);
            if (worldObj.spawnEntityInWorld(drop)) setDead();
        } finally {
            placingReturn = false;
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) {
        n.setTag("BoardStack", getItemStack().writeToNBT(new NBTTagCompound()));
        n.setInteger("Color", getColor());
        n.setBoolean("IsDefColor", isDefaultColor());
        n.setBoolean("RemoveSoon", isRemoveLogic());
        n.setInteger("RemoveIn", Math.max(0, removeIn));
        if (returnPlayer != null) n.setString("ReturnPlayer", returnPlayer.toString());
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) {
        ItemStack s = ItemStack.loadItemStackFromNBT(n.getCompoundTag("BoardStack"));
        setItemStack(s != null && s.getItem() == ModItems.STRADDLEBOARD ? s : new ItemStack(ModItems.STRADDLEBOARD));
        setColor(n.getInteger("Color"));
        setDefaultColor(n.getBoolean("IsDefColor"));
        dataWatcher.updateObject(24, (byte) (n.getBoolean("RemoveSoon") ? 1 : 0));
        removeIn = MathHelper.clamp_int(n.getInteger("RemoveIn"), 0, 5);
        try {
            returnPlayer = UUID.fromString(n.getString("ReturnPlayer"));
        } catch (IllegalArgumentException e) {
            returnPlayer = null;
        }
        charging = false;
        chargeTicks = jumpFor = 0;
        boardForwards = 0;
    }
}
