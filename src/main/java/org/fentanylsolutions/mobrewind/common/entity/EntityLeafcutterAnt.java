/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterRegistry;
import org.fentanylsolutions.mobrewind.common.block.LeafcutterWorldData;
import org.fentanylsolutions.mobrewind.common.block.TileEntityLeafcutterAnthill;
import org.fentanylsolutions.mobrewind.common.entity.ai.LeafcutterMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.SteppingGroundNavigator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorAnimalLove;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

/**
 * One movement authority, protected leaf/colony transactions, persistent queen state and bounded attachment changes.
 */
public final class EntityLeafcutterAnt extends EntityAnimal implements IAnimatedEntity, IModernKnockbackEntity {

    public static final Animation ANIMATION_BITE = Animation.create(13);
    private Animation animation = NO_ANIMATION;
    private int animationTick, haveBabyCooldown, stayOutOfHiveCountdown, forageTargetTicks, leafTicks, attackCooldown,
        angerTime;
    private boolean noAI, acting, dropping, descending;
    private EntityLivingBase animationVictim;
    private UUID angerTarget;
    private ChunkCoordinates hivePos, leafTarget;
    private EntityLeafcutterAnt caravanHead, caravanTail;
    private final LeafcutterMoveHelper movement;
    private ForgeDirection oldAttachment = ForgeDirection.DOWN;
    public float attachChangeProgress, prevAttachChangeProgress;
    private int verticalIntentTicks;
    private int forageSearchTicks, hiveSearchTicks, repathTicks, wanderTicks, attachmentTicks;
    private double destinationX, destinationY, destinationZ;
    private boolean destination;
    private ForgeDirection observedAttachment = ForgeDirection.DOWN;

    public EntityLeafcutterAnt(World world) {
        super(world);
        setSize(.8F, .5F);
        stepHeight = .5F;
        movement = new LeafcutterMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(movement);
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new SteppingGroundNavigator(this, world));
        tasks.addTask(0, new EntityAIBase() {

            {
                setMutexBits(3);
            }

            @Override
            public boolean shouldExecute() {
                return !noAI;
            }

            @Override
            public void updateTask() {
                brain();
            }

            @Override
            public void resetTask() {
                stopMoving();
            }
        });
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, (byte) 0);
        dataWatcher.addObject(22, 0);
        dataWatcher.addObject(23, 1F);
        dataWatcher.addObject(24, 0);
        dataWatcher.addObject(25, 0);
        dataWatcher.addObject(26, 0);
        dataWatcher.addObject(27, 0);
        dataWatcher.addObject(28, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25F);
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(20) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        int f = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, (byte) (value ? f | bit : f & ~bit));
    }

    public boolean isQueen() {
        return flag(2);
    }

    public void setQueen(boolean value) {
        boolean changed = value != isQueen();
        flag(2, value);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(value ? 36 : 8);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(value ? 6 : 2);
        if (changed && value) setHealth(36);
        else if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
        resize();
        if (value) setAttachment(ForgeDirection.DOWN);
    }

    private void resize() {
        double x = posX, y = posY, z = posZ;
        float s = isChild() ? .5F : 1;
        setSize(isQueen() ? 1.25F : .8F, isQueen() ? .98F : .5F);
        // EntityAgeable.setSize updates the stored base; setScale applies it to the collision box.
        setScale(s);
        setPosition(x, y, z);
        stepHeight = isQueen() ? 1 : .5F;
    }

    @Override
    public void setScaleForAge(boolean child) {
        resize();
    }

    public boolean hasLeaf() {
        return flag(1);
    }

    public void setLeaf(boolean value) {
        flag(1, value);
        if (!value) leafTicks = 0;
    }

    public float getAntScale() {
        return dataWatcher.getWatchableObjectFloat(23);
    }

    public void setAntScale(float scale) {
        dataWatcher.updateObject(23, Float.isFinite(scale) ? MathHelper.clamp_float(scale, .1F, 2F) : 1F);
    }

    public ForgeDirection getAttachmentFacing() {
        return ForgeDirection.getOrientation(dataWatcher.getWatchableObjectByte(21));
    }

    public ForgeDirection getPreviousAttachment() {
        return oldAttachment;
    }

    public boolean isDescending() {
        return flag(8);
    }

    public void setAttachment(ForgeDirection face) {
        if (face == null || face == ForgeDirection.UNKNOWN || isQueen()) face = ForgeDirection.DOWN;
        if (face == getAttachmentFacing()) return;
        oldAttachment = getAttachmentFacing();
        dataWatcher.updateObject(21, (byte) face.ordinal());
        prevAttachChangeProgress = attachChangeProgress = 1;
    }

    public int getRemainingPersistentAngerTime() {
        return dataWatcher.getWatchableObjectInt(22);
    }

    public int getBabyCooldown() {
        return haveBabyCooldown;
    }

    public void setStayOutOfHiveCountdown(int ticks) {
        stayOutOfHiveCountdown = Math.max(0, ticks);
    }

    public int getStayOutOfHiveCountdown() {
        return stayOutOfHiveCountdown;
    }

    public ChunkCoordinates getHivePos() {
        return hivePos == null ? null : new ChunkCoordinates(hivePos);
    }

    public void setHivePos(int x, int y, int z) {
        hivePos = new ChunkCoordinates(x, y, z);
    }

    public Block getHarvestedBlock() {
        return Block.getBlockById(dataWatcher.getWatchableObjectInt(24));
    }

    public int getHarvestedMeta() {
        return dataWatcher.getWatchableObjectInt(28);
    }

    public ChunkCoordinates getHarvestedPos() {
        return flag(16)
            ? new ChunkCoordinates(
                dataWatcher.getWatchableObjectInt(25),
                dataWatcher.getWatchableObjectInt(26),
                dataWatcher.getWatchableObjectInt(27))
            : null;
    }

    public void setHarvested(int x, int y, int z, Block block, int meta) {
        dataWatcher.updateObject(24, Block.getIdFromBlock(block));
        dataWatcher.updateObject(28, meta);
        dataWatcher.updateObject(25, x);
        dataWatcher.updateObject(26, y);
        dataWatcher.updateObject(27, z);
        flag(16, true);
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean value) {
        noAI = value;
        if (value) {
            stopMoving();
            setAttackTarget(null);
            setRevengeTarget(null);
            setAnimation(NO_ANIMATION);
            leaveCaravan();
        }
    }

    public void stopMoving() {
        destination = false;
        getNavigator().clearPathEntity();
        if (movement != null) movement.stop();
        setMoveForward(0);
        moveStrafing = 0;
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
    }

    @Override
    public boolean isOnLadder() {
        return !isQueen() && (getAttachmentFacing() != ForgeDirection.DOWN || isCollidedHorizontally);
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    protected void fall(float amount) {}

    @Override
    protected void func_145780_a(int x, int y, int z, Block b) {}

    @Override
    public void knockBack(Entity e, float amount, double x, double z) {
        ModernKnockback.apply(this, -x, -z, .4);
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        ModernKnockback.bonus(this, x, z);
    }

    @Override
    protected void setBeenAttacked() {
        velocityChanged = true;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return true;
    }

    @Override
    public void applyEntityCollision(Entity other) {
        if (!LeafcutterRegistry.anteater(other)) super.applyEntityCollision(other);
    }

    @Override
    public EntityLeafcutterAnt createChild(EntityAgeable other) {
        return null;
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return false;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setAntScale(.75F + rand.nextFloat() * .3F);
        return super.onSpawnWithEgg(data);
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:" + (isQueen() ? "leafcutter_ant_queen_hurt" : "leafcutter_ant_hurt");
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    public void setRotationYawHead(float yaw) {}

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage) return;
        super.setAttackTarget(target);
    }

    private boolean valid(EntityLivingBase e) {
        return isEntityAlive() && !noAI
            && e != null
            && e != this
            && e.worldObj == worldObj
            && e.isEntityAlive()
            && !isOnSameTeam(e)
            && !(e instanceof EntityLeafcutterAnt)
            && !(e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage);
    }

    public void pacify() {
        angerTime = 0;
        angerTarget = null;
        dataWatcher.updateObject(22, 0);
        setAttackTarget(null);
        setRevengeTarget(null);
        animationVictim = null;
    }

    public void angerAt(EntityLivingBase target) {
        if (noAI || !valid(target)
            || !LeafcutterRegistry.permit(Kind.ANGER, worldObj, this, target, (int) posX, (int) posY, (int) posZ, null)
            || !valid(target)) return;
        angerTime = 200 + rand.nextInt(201);
        angerTarget = target.getUniqueID();
        dataWatcher.updateObject(22, angerTime);
        setAttackTarget(target);
    }

    @Override
    public boolean attackEntityAsMob(Entity other) {
        if (noAI || acting
            || worldObj.isRemote
            || !(other instanceof EntityLivingBase)
            || !valid((EntityLivingBase) other)
            || animation != NO_ANIMATION) return false;
        setAnimation(ANIMATION_BITE);
        animationVictim = (EntityLivingBase) other;
        return true;
    }

    private void bite() {
        EntityLivingBase v = animationVictim;
        double reach = v == null ? 0 : v.width + width + 1;
        if (acting || noAI
            || !valid(v)
            || v != getAttackTarget()
            || getDistanceSqToEntity(v) >= reach * reach
            || !canEntityBeSeen(v)) return;
        acting = true;
        try {
            if (!LeafcutterRegistry.permit(Kind.BITE, worldObj, this, v, (int) posX, (int) posY, (int) posZ, null)
                || noAI
                || !valid(v)
                || v != getAttackTarget()
                || getDistanceSqToEntity(v) >= reach * reach
                || !canEntityBeSeen(v)) return;
            RejectedMobHitState state = new RejectedMobHitState(v);
            int love = v instanceof EntityAnimal ? ((AccessorAnimalLove) (Object) v).mobrewind$getLoveTime() : 0;
            float hp = v.getHealth() + v.getAbsorptionAmount();
            if (!v.attackEntityFrom(
                DamageSource.causeMobDamage(this),
                (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue())
                || v.getHealth() + v.getAbsorptionAmount() >= hp) {
                state.restore();
                if (love > 0 && !((EntityAnimal) v).isInLove())
                    ((AccessorAnimalLove) (Object) v).mobrewind$setLoveTime(love);
            }
        } finally {
            acting = false;
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (worldObj.isRemote) return false;
        RejectedMobHitState state = new RejectedMobHitState(this);
        float hp = getHealth() + getAbsorptionAmount();
        boolean accepted = super.attackEntityFrom(source, amount) && getHealth() + getAbsorptionAmount() < hp;
        if (!accepted) state.restore();
        else if (source.getEntity() instanceof EntityLivingBase) {
            EntityLivingBase v = (EntityLivingBase) source.getEntity();
            angerAt(v);
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLeafcutterAnt.class, boundingBox.expand(32, 16, 32))) {
                EntityLeafcutterAnt a = (EntityLeafcutterAnt) o;
                if (a != this && a.canEntityBeSeen(v)) a.angerAt(v);
            }
        }
        return accepted;
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation a) {
        if (a == null) a = NO_ANIMATION;
        if (animation == a) return;
        animation = a;
        animationTick = 0;
        animationVictim = null;
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int t) {
        animationTick = t;
    }

    @Override
    public Animation[] getAnimations() {
        return new Animation[] { ANIMATION_BITE };
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (!LeafcutterRegistry.food(held)) return super.interact(player);
        if (worldObj.isRemote) return true;
        if (noAI || acting || !isEntityAlive()) return false;
        int slot = player.inventory.currentItem, age = getGrowingAge(), cooldown = haveBabyCooldown;
        boolean creative = player.capabilities.isCreativeMode, queen = isQueen();
        ItemStack copy = held.copy();
        acting = true;
        try {
            if (!LeafcutterRegistry.permit(Kind.FEED, worldObj, this, player, (int) posX, (int) posY, (int) posZ, held)
                || !freshFeed(player, held, copy, slot, creative, queen, age, cooldown)) return false;
            if (queen && cooldown == 0) {
                if (!LeafcutterRegistry
                    .permit(Kind.BIRTH, worldObj, this, player, (int) posX, (int) posY, (int) posZ, held)
                    || !freshFeed(player, held, copy, slot, creative, queen, age, cooldown)) return false;
                EntityLeafcutterAnt baby = new EntityLeafcutterAnt(worldObj);
                baby.setGrowingAge(-24000);
                baby.setPosition(posX, posY, posZ);
                if (!worldObj.func_147461_a(baby.boundingBox)
                    .isEmpty()) return false;
                haveBabyCooldown = 24000;
                if (!worldObj.spawnEntityInWorld(baby)) {
                    baby.setDead();
                    if (haveBabyCooldown == 24000) haveBabyCooldown = cooldown;
                    return false;
                }
                if (!freshFeed(player, held, copy, slot, creative, queen, age, 24000)) {
                    baby.setDead();
                    if (haveBabyCooldown == 24000) haveBabyCooldown = cooldown;
                    return false;
                }
                setGrowingAge(0);
                worldObj.setEntityState(this, (byte) 18);
            } else {
                heal(3);
                worldObj.setEntityState(this, (byte) 48);
            }
            if (!creative) {
                held.stackSize--;
                if (held.stackSize == 0) player.inventory.setInventorySlotContents(slot, null);
                player.inventory.markDirty();
            }
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLeafcutterAnt.class, boundingBox.expand(20, 6, 20)))
                ((EntityLeafcutterAnt) o).pacify();
            pacify();
            return true;
        } finally {
            acting = false;
        }
    }

    private boolean freshFeed(EntityPlayer p, ItemStack held, ItemStack copy, int slot, boolean creative, boolean queen,
        int age, int cooldown) {
        return !noAI && isEntityAlive()
            && p.isEntityAlive()
            && p.worldObj == worldObj
            && p.inventory.currentItem == slot
            && p.getHeldItem() == held
            && ItemStack.areItemStacksEqual(held, copy)
            && p.capabilities.isCreativeMode == creative
            && isQueen() == queen
            && getGrowingAge() == age
            && haveBabyCooldown == cooldown;
    }

    @Override
    public void handleHealthUpdate(byte id) {
        if (id == 48) {
            for (int i = 0; i < 3; i++) worldObj.spawnParticle(
                "happyVillager",
                posX + (rand.nextDouble() - .5) * width,
                posY + rand.nextDouble() * height + .5,
                posZ + (rand.nextDouble() - .5) * width,
                0,
                0,
                0);
        } else super.handleHealthUpdate(id);
    }

    @Override
    protected void dropFewItems(boolean hit, int looting) {
        if (worldObj.isRemote || dropping
            || !isQueen()
            || !worldObj.getGameRules()
                .getGameRuleBooleanValue("doMobLoot"))
            return;
        dropping = true;
        int count = rand.nextInt(2) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        if (count > 0) LeafcutterWorldData
            .queueItem(worldObj, posX, posY, posZ, new ItemStack(ModItems.LEAFCUTTER_ANT_PUPA, count));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Queen", isQueen());
        n.setBoolean("Leaf", hasLeaf());
        n.setFloat("AntScale", getAntScale());
        n.setByte("AttachFace", (byte) getAttachmentFacing().ordinal());
        n.setBoolean("Descending", isDescending());
        n.setInteger("BabyCooldown", haveBabyCooldown);
        n.setInteger("CannotEnterHiveTicks", stayOutOfHiveCountdown);
        n.setBoolean("NoAI", noAI);
        n.setInteger("AngerTime", angerTime);
        if (angerTarget != null) n.setString("AngerTarget", angerTarget.toString());
        if (hivePos != null) {
            n.setInteger("HiveX", hivePos.posX);
            n.setInteger("HiveY", hivePos.posY);
            n.setInteger("HiveZ", hivePos.posZ);
            n.setInteger("HiveDimension", worldObj.provider.dimensionId);
        }
        ChunkCoordinates leaf = getHarvestedPos();
        if (leaf != null) {
            n.setInteger("HLPX", leaf.posX);
            n.setInteger("HLPY", leaf.posY);
            n.setInteger("HLPZ", leaf.posZ);
            n.setString("HarvestedBlock", Block.blockRegistry.getNameForObject(getHarvestedBlock()));
            n.setInteger("HarvestedMeta", getHarvestedMeta());
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        float hp = getHealth();
        setQueen(n.getBoolean("Queen"));
        setHealth(Math.min(hp, getMaxHealth()));
        setLeaf(n.getBoolean("Leaf"));
        setAntScale(n.hasKey("AntScale") ? n.getFloat("AntScale") : 1);
        setAttachment(ForgeDirection.getOrientation(n.getByte("AttachFace")));
        descending = n.getBoolean("Descending");
        flag(8, descending);
        haveBabyCooldown = Math.max(0, n.getInteger("BabyCooldown"));
        stayOutOfHiveCountdown = Math.max(0, n.getInteger("CannotEnterHiveTicks"));
        angerTime = Math.max(0, n.getInteger("AngerTime"));
        dataWatcher.updateObject(22, angerTime);
        angerTarget = null;
        try {
            if (n.hasKey("AngerTarget")) angerTarget = UUID.fromString(n.getString("AngerTarget"));
        } catch (IllegalArgumentException ignored) {}
        hivePos = null;
        if (n.hasKey("HiveX") && n.getInteger("HiveDimension") == worldObj.provider.dimensionId)
            setHivePos(n.getInteger("HiveX"), n.getInteger("HiveY"), n.getInteger("HiveZ"));
        Block b = Block.getBlockFromName(n.getString("HarvestedBlock"));
        if (b != null && n.hasKey("HLPX")) setHarvested(
            n.getInteger("HLPX"),
            n.getInteger("HLPY"),
            n.getInteger("HLPZ"),
            b,
            n.getInteger("HarvestedMeta"));
        setAnimation(NO_ANIMATION);
        setNoAI(n.getBoolean("NoAI"));
    }

    public void leaveCaravan() {
        if (caravanHead != null && caravanHead.caravanTail == this) caravanHead.caravanTail = null;
        caravanHead = null;
    }

    public boolean joinCaravan(EntityLeafcutterAnt head) {
        if (head == null || head == this
            || head.worldObj != worldObj
            || head.caravanTail != null
            || !head.isEntityAlive()) return false;
        EntityLeafcutterAnt p = head;
        for (int depth = 0; p != null; depth++, p = p.caravanHead) if (p == this || depth >= 8) return false;
        leaveCaravan();
        caravanHead = head;
        head.caravanTail = this;
        return true;
    }

    public EntityLeafcutterAnt getCaravanHead() {
        return caravanHead;
    }

    @Override
    public void setDead() {
        leaveCaravan();
        if (caravanTail != null) {
            caravanTail.caravanHead = null;
            caravanTail = null;
        }
        super.setDead();
    }

    private void brain() {
        if (noAI || !isEntityAlive()) return;
        if (isInWater()) {
            getJumpHelper().setJumping();
            setAttachment(ForgeDirection.DOWN);
        }
        EntityLivingBase target = getAttackTarget();
        if (valid(target)) {
            leafTarget = null;
            leaveCaravan();
            double reach = target.width + width + 1;
            if (getDistanceSqToEntity(target) < reach * reach * .8 && canEntityBeSeen(target)) {
                stopMoving();
                movement.face(target.posX, target.posY, target.posZ);
                if (attackCooldown == 0 && attackEntityAsMob(target)) attackCooldown = 13;
            } else go(target.posX, target.posY, target.posZ, 1.4);
            return;
        }
        if (target != null) setAttackTarget(null);
        if (hivePos != null && ticksExisted % 20 == 0
            && worldObj.blockExists(hivePos.posX, hivePos.posY, hivePos.posZ)
            && !(worldObj
                .getTileEntity(hivePos.posX, hivePos.posY, hivePos.posZ) instanceof TileEntityLeafcutterAnthill))
            hivePos = null;
        if (hivePos == null && hiveSearchTicks == 0) {
            hiveSearchTicks = 400;
            for (TileEntityLeafcutterAnthill h : TileEntityLeafcutterAnthill.nearby(worldObj, posX, posY, posZ, 100))
                if (!h.isFullOfAnts()) {
                    setHivePos(h.xCoord, h.yCoord, h.zCoord);
                    break;
                }
        }
        if ((hasLeaf() || isQueen()) && stayOutOfHiveCountdown == 0
            && hivePos != null
            && worldObj.blockExists(hivePos.posX, hivePos.posY, hivePos.posZ)) {
            TileEntityLeafcutterAnthill hive = worldObj
                .getTileEntity(hivePos.posX, hivePos.posY, hivePos.posZ) instanceof TileEntityLeafcutterAnthill
                    ? (TileEntityLeafcutterAnthill) worldObj.getTileEntity(hivePos.posX, hivePos.posY, hivePos.posZ)
                    : null;
            if (hive != null && !hive.isFullOfAnts()) {
                leaveCaravan();
                leafTarget = null;
                if (hive.atEntrance(this)) {
                    stopMoving();
                    hive.tryEnterHive(this, hasLeaf());
                } else go(hivePos.posX + .5, hivePos.posY + 1, hivePos.posZ + .5, 1);
                return;
            }
        }
        EntityPlayer tempting = null;
        double near = 100;
        for (Object o : worldObj.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            double d = getDistanceSqToEntity(p);
            if (p.isEntityAlive() && LeafcutterRegistry.food(p.getHeldItem()) && d < near && canEntityBeSeen(p)) {
                tempting = p;
                near = d;
            }
        }
        if (tempting != null) {
            leaveCaravan();
            leafTarget = null;
            if (near < 2.25) stopMoving();
            else go(tempting.posX, tempting.posY, tempting.posZ, 1);
            return;
        }
        if (!isQueen() && !isChild() && !hasLeaf()) {
            if (leafTarget != null && ++forageTargetTicks > 1200) {
                leafTarget = null;
                forageSearchTicks = 100;
                stopMoving();
            }
            if (leafTarget != null && (!worldObj.blockExists(leafTarget.posX, leafTarget.posY, leafTarget.posZ)
                || !LeafcutterRegistry.leaves(worldObj, leafTarget.posX, leafTarget.posY, leafTarget.posZ)))
                leafTarget = null;
            if (leafTarget == null && forageSearchTicks == 0) {
                leafTarget = findLeaves();
                forageSearchTicks = 100 + rand.nextInt(100);
                leafTicks = 0;
                forageTargetTicks = 0;
            }
            if (leafTarget != null) {
                leaveCaravan();
                double d = getDistanceSq(leafTarget.posX + .5, leafTarget.posY + .5, leafTarget.posZ + .5);
                if (d < 4) {
                    stopMoving();
                    movement.face(leafTarget.posX + .5, leafTarget.posY, leafTarget.posZ + .5);
                    if (animation == NO_ANIMATION) setAnimation(ANIMATION_BITE);
                    if (++leafTicks > 6) {
                        harvestLeaf(leafTarget.posX, leafTarget.posY, leafTarget.posZ);
                        leafTarget = null;
                        leafTicks = 0;
                    }
                } else {
                    leafTicks = 0;
                    go(leafTarget.posX + .5, leafTarget.posY, leafTarget.posZ + .5, 1);
                }
                return;
            }
            if (caravanHead != null && (!caravanHead.isEntityAlive() || getDistanceSqToEntity(caravanHead) > 26 * 26))
                leaveCaravan();
            if (caravanHead == null && ticksExisted % 40 == 0) {
                double best = 16 * 16;
                for (Object o : worldObj
                    .getEntitiesWithinAABB(EntityLeafcutterAnt.class, boundingBox.expand(16, 4, 16))) {
                    EntityLeafcutterAnt a = (EntityLeafcutterAnt) o;
                    double d = getDistanceSqToEntity(a);
                    if (a != this && !a.isQueen()
                        && a.hasLeaf()
                        && a.caravanTail == null
                        && d > 4
                        && d < best
                        && joinCaravan(a)) best = d;
                }
            }
            if (caravanHead != null) {
                if (getDistanceSqToEntity(caravanHead) > 4) go(caravanHead.posX, caravanHead.posY, caravanHead.posZ, 1);
                else stopMoving();
                return;
            }
        }
        if (wanderTicks == 0) {
            wanderTicks = 80 + rand.nextInt(120);
            int x = MathHelper.floor_double(posX) + rand.nextInt(15) - 7,
                z = MathHelper.floor_double(posZ) + rand.nextInt(15) - 7, y = MathHelper.floor_double(posY);
            if (worldObj.blockExists(x, y, z)) {
                for (int dy = 2; dy >= -3; dy--)
                    if (worldObj.isAirBlock(x, y + dy, z) && worldObj.getBlock(x, y + dy - 1, z)
                        .getMaterial()
                        .blocksMovement()) {
                            go(x + .5, y + dy, z + .5, 1);
                            break;
                        }
            }
        }
    }

    private void go(double x, double y, double z, double speed) {
        boolean changed = !destination
            || Math.abs(destinationX - x) + Math.abs(destinationY - y) + Math.abs(destinationZ - z) > 1;
        if (changed || repathTicks == 0) {
            destination = true;
            destinationX = x;
            destinationY = y;
            destinationZ = z;
            repathTicks = 15;
            getNavigator().tryMoveToXYZ(x, y, z, speed);
        }
        if (getNavigator().noPath() || !isQueen()
            && (getAttachmentFacing() != ForgeDirection.DOWN || isCollidedHorizontally && y > posY + .5)) {
            getNavigator().clearPathEntity();
            movement.setMoveTo(x, y, z, speed);
        }
    }

    private ChunkCoordinates findLeaves() {
        int cx = MathHelper.floor_double(posX), cy = MathHelper.floor_double(posY), cz = MathHelper.floor_double(posZ);
        int radius = hivePos == null ? 15 : 30, checks = 0;
        ChunkCoordinates chosen = null;
        double best = Double.MAX_VALUE;
        for (int r = 0; r <= radius && checks < 27000; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++)
                if (Math.max(Math.abs(dx), Math.abs(dz)) == r) for (int dy = -3; dy <= 3; dy++) {
                    if (++checks > 27000) break;
                    int x = cx + dx, y = cy + dy, z = cz + dz;
                    if (y < 1 || y >= worldObj.getActualHeight()
                        || !worldObj.blockExists(x, y, z)
                        || !LeafcutterRegistry.leaves(worldObj, x, y, z)) continue;
                    double d = getDistanceSq(x + .5, y + .5, z + .5);
                    if (d < best) {
                        best = d;
                        chosen = new ChunkCoordinates(x, y, z);
                    }
                }
            if (chosen != null && r * r > best) break;
        }
        return chosen;
    }

    public boolean harvestLeaf(int x, int y, int z) {
        if (worldObj.isRemote || acting
            || noAI
            || !isEntityAlive()
            || isQueen()
            || isChild()
            || hasLeaf()
            || getDistanceSq(x + .5, y + .5, z + .5) >= 4
            || !worldObj.blockExists(x, y, z)
            || !LeafcutterRegistry.leaves(worldObj, x, y, z)) return false;
        Block b = worldObj.getBlock(x, y, z);
        int meta = worldObj.getBlockMetadata(x, y, z);
        acting = true;
        try {
            if (!LeafcutterRegistry.permit(Kind.HARVEST_LEAF, worldObj, this, null, x, y, z, null)
                || !freshLeaf(x, y, z, b, meta)) return false;
            if (worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")
                && rand.nextFloat() < MobConfig.leafcutterAntBreakLeavesChance) {
                if (!LeafcutterRegistry.permit(Kind.BREAK_LEAF, worldObj, this, null, x, y, z, null)
                    || !freshLeaf(x, y, z, b, meta)) return false;
                if (worldObj.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing") && !worldObj.setBlockToAir(x, y, z)) return false;
            }
            setHarvested(x, y, z, b, meta);
            setLeaf(true);
            worldObj.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(b) + (meta << 12));
            return true;
        } finally {
            acting = false;
        }
    }

    private boolean freshLeaf(int x, int y, int z, Block b, int meta) {
        return !noAI && isEntityAlive()
            && !isQueen()
            && !isChild()
            && !hasLeaf()
            && getDistanceSq(x + .5, y + .5, z + .5) < 4
            && worldObj.blockExists(x, y, z)
            && worldObj.getBlock(x, y, z) == b
            && worldObj.getBlockMetadata(x, y, z) == meta;
    }

    @Override
    public void onLivingUpdate() {
        if (!worldObj.isRemote && noAI) stopMoving();
        super.onLivingUpdate();
        AnimationHandler.INSTANCE.updateAnimations(this);
        resize();
        prevAttachChangeProgress = attachChangeProgress;
        ForgeDirection face = getAttachmentFacing();
        if (observedAttachment != face) {
            oldAttachment = observedAttachment;
            observedAttachment = face;
            prevAttachChangeProgress = attachChangeProgress = 1;
        } else attachChangeProgress = Math.max(0, attachChangeProgress - .25F);
        rotationYawHead = renderYawOffset = rotationYaw;
        prevRotationYawHead = prevRenderYawOffset = prevRotationYaw;
        if (worldObj.isRemote) return;
        if (haveBabyCooldown > 0) haveBabyCooldown--;
        if (stayOutOfHiveCountdown > 0) stayOutOfHiveCountdown--;
        if (attackCooldown > 0) attackCooldown--;
        if (forageSearchTicks > 0) forageSearchTicks--;
        if (hiveSearchTicks > 0) hiveSearchTicks--;
        if (repathTicks > 0) repathTicks--;
        if (wanderTicks > 0) wanderTicks--;
        if (attachmentTicks > 0) attachmentTicks--;
        if (angerTime > 0) {
            angerTime--;
            dataWatcher.updateObject(22, angerTime);
            if (angerTime == 0) pacify();
            else if (getAttackTarget() == null && angerTarget != null) for (Object o : worldObj.loadedEntityList) {
                if (o instanceof EntityLivingBase && angerTarget.equals(((Entity) o).getUniqueID())
                    && valid((EntityLivingBase) o)) {
                    setAttackTarget((EntityLivingBase) o);
                    break;
                }
            }
        }
        if (!noAI && animation == ANIMATION_BITE && animationTick == 6) bite();
        updateAttachment();
        if (MobRewind.isDebugMode() && ticksExisted % 20 == 0
            && ticksExisted < 2400
            && getCustomNameTag().startsWith("LeafQa"))
            MobRewind.LOG.info(
                "[LEAFCUTTER_TRACE] id={} queen={} leaf={} face={} descend={} pos={},{},{} motion={},{},{} yaw={} previousYaw={} hive={} cooldown={} animation={}",
                getEntityId(),
                isQueen(),
                hasLeaf(),
                getAttachmentFacing(),
                isDescending(),
                posX,
                posY,
                posZ,
                motionX,
                motionY,
                motionZ,
                rotationYaw,
                prevRotationYaw,
                hivePos,
                haveBabyCooldown,
                animationTick);
    }

    private boolean touches(ForgeDirection d) {
        AxisAlignedBB b = boundingBox.getOffsetBoundingBox(d.offsetX * .1, d.offsetY * .1, d.offsetZ * .1);
        return !worldObj.func_147461_a(b)
            .isEmpty();
    }

    private void updateAttachment() {
        if (isQueen() || isInWater()) {
            setAttachment(ForgeDirection.DOWN);
            return;
        }
        ForgeDirection current = getAttachmentFacing(), next = ForgeDirection.DOWN;
        boolean climbing = movement.isUpdating() && movement.verticalIntent() != 0;
        if (!onGround && touches(ForgeDirection.UP)) next = ForgeDirection.UP;
        else if (current != ForgeDirection.DOWN && current != ForgeDirection.UP
            && touches(current)
            && !movement.awayFrom(current)
            && (!onGround || climbing)) next = current;
        else if (!onGround || climbing) for (ForgeDirection d : new ForgeDirection[] { ForgeDirection.NORTH,
            ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST }) if (touches(d) && !movement.awayFrom(d)) {
                next = d;
                break;
            }
        if (next != current && (attachmentTicks == 0 || next == ForgeDirection.DOWN && !touches(current))) {
            setAttachment(next);
            attachmentTicks = 4;
        }
        double intent = movement.verticalIntent();
        if (intent != 0 && (intent < 0) != descending) {
            if (++verticalIntentTicks >= 5) {
                descending = intent < 0;
                flag(8, descending);
                verticalIntentTicks = 0;
            }
        } else verticalIntentTicks = 0;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            updateGait();
            return;
        }
        ForgeDirection face = getAttachmentFacing();
        if (!isQueen() && face != ForgeDirection.DOWN && touches(face) && !movement.awayFrom(face) && !isInWater()) {
            if (face == ForgeDirection.UP) {
                moveFlying(strafe, forward, .08F);
                motionY = .04;
            } else {
                moveFlying(strafe, forward, .04F);
                motionX += face.offsetX * .02;
                motionZ += face.offsetZ * .02;
                motionY = noAI ? 0 : movement.verticalIntent() * .14;
            }
            motionX = MathHelper.clamp_double(motionX, -.16, .16);
            motionZ = MathHelper.clamp_double(motionZ, -.16, .16);
            moveEntity(motionX, motionY, motionZ);
            motionX *= .6;
            motionZ *= .6;
            motionY = 0;
            fallDistance = 0;
            updateGait();
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private void updateGait() {
        double dx = posX - prevPosX, dy = posY - prevPosY, dz = posZ - prevPosZ;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (Math.min(1, Math.sqrt(dx * dx + dy * dy + dz * dz) * 4) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }
}
