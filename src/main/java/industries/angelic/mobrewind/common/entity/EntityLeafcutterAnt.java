/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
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

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.leafcutter.LeafcutterActionEvent.Kind;
import industries.angelic.mobrewind.api.leafcutter.LeafcutterRegistry;
import industries.angelic.mobrewind.common.block.LeafcutterWorldData;
import industries.angelic.mobrewind.common.block.TileEntityLeafcutterAnthill;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;
import industries.angelic.mobrewind.mixins.early.minecraft.AccessorAnimalLove;

/**
 * One movement authority, protected leaf/colony transactions, persistent queen state and bounded attachment changes.
 */
public final class EntityLeafcutterAnt extends EntityAnimal
    implements IAnimatedEntity, IModernKnockbackEntity, ModernGait {

    /** Its paths over the ground; off a path, and on walls and ceilings, its brain steers it straight. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /**
     * Mob Rewind's leafcutter ant brain, in the order it had: fighting, carrying a leaf home, a player with food,
     * foraging leaves, following a caravan, wandering. Alex's Mobs' MeleeAttackGoal, ReturnToHiveGoal,
     * TameableAITempt, LeafcutterAntAIForageLeaves, LeafcutterAntAIFollowCaravan and AnimalAIWanderRanged in all but
     * name. Its head is fixed to its body.
     */
    public static final Behavior<EntityLeafcutterAnt> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityLeafcutterAnt>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "melee", Melee::new)
                    .add(2, "returnToHive", ReturnToHive::new)
                    .add(3, "tempt", Tempt::new)
                    .add(4, "forageLeaves", ForageLeaves::new)
                    .add(5, "followCaravan", FollowCaravan::new)
                    .add(6, "wander", Wander::new)
                    .build(),
                ModernGoals.controls(EntityLeafcutterAnt::isNoAI)))
        .walk(WalkProfile.NATURAL)
        .headAlongBody()
        .build();

    public static final Animation ANIMATION_BITE = Animation.create(13);
    private Animation animation = NO_ANIMATION;
    private int animationTick, haveBabyCooldown, stayOutOfHiveCountdown, forageTargetTicks, leafTicks, attackCooldown,
        angerTime;
    private boolean noAI, acting, dropping, descending;
    private EntityLivingBase animationVictim;
    private UUID angerTarget;
    private ChunkCoordinates hivePos, leafTarget;
    private EntityLeafcutterAnt caravanHead, caravanTail;
    /** How its brain moves it: the controls of the goal running it this tick, or nothing outside a goal. */
    private Steer steer = Steer.NONE;
    /** The goal running it is moving it to its destination, which its wall travel climbs toward. */
    private boolean moving;
    private ForgeDirection oldAttachment = ForgeDirection.DOWN;
    public float attachChangeProgress, prevAttachChangeProgress;
    private int verticalIntentTicks;
    private int forageSearchTicks, hiveSearchTicks, caravanSearchTicks, repathTicks, wanderTicks, attachmentTicks;
    private double destinationX, destinationY, destinationZ;
    private boolean destination;
    private ForgeDirection observedAttachment = ForgeDirection.DOWN;

    public EntityLeafcutterAnt(World world) {
        super(world);
        setSize(.8F, .5F);
        stepHeight = .5F;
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
        moving = false;
        steer.halt();
    }

    @Override
    public boolean isAIEnabled() {
        return true;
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

    private void updateHive() {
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
    }

    private void meleeTick() {
        EntityLivingBase target = getAttackTarget();
        leafTarget = null;
        leaveCaravan();
        double reach = target.width + width + 1;
        if (getDistanceSqToEntity(target) < reach * reach * .8 && canEntityBeSeen(target)) {
            stopMoving();
            steer.face(target.posX, target.posY, target.posZ);
            if (attackCooldown == 0 && attackEntityAsMob(target)) attackCooldown = 13;
        } else go(target.posX, target.posY, target.posZ, 1.4);
    }

    /** Its hive with room, for a queen or an ant carrying a leaf that may go in. */
    private TileEntityLeafcutterAnthill homeHive() {
        if (!(hasLeaf() || isQueen()) || stayOutOfHiveCountdown != 0
            || hivePos == null
            || !worldObj.blockExists(hivePos.posX, hivePos.posY, hivePos.posZ)) return null;
        TileEntityLeafcutterAnthill hive = worldObj
            .getTileEntity(hivePos.posX, hivePos.posY, hivePos.posZ) instanceof TileEntityLeafcutterAnthill
                ? (TileEntityLeafcutterAnthill) worldObj.getTileEntity(hivePos.posX, hivePos.posY, hivePos.posZ)
                : null;
        return hive != null && !hive.isFullOfAnts() ? hive : null;
    }

    private void returnTick(TileEntityLeafcutterAnthill hive) {
        leaveCaravan();
        leafTarget = null;
        if (hive.atEntrance(this)) {
            stopMoving();
            hive.tryEnterHive(this, hasLeaf());
        } else go(hivePos.posX + .5, hivePos.posY + 1, hivePos.posZ + .5, 1);
    }

    /** The nearest player in sight within 10 blocks holding its food. */
    private EntityPlayer tempter() {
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
        return tempting;
    }

    private void temptTick(EntityPlayer tempting) {
        leaveCaravan();
        leafTarget = null;
        if (getDistanceSqToEntity(tempting) < 2.25) stopMoving();
        else go(tempting.posX, tempting.posY, tempting.posZ, 1);
    }

    private boolean forager() {
        return !isQueen() && !isChild() && !hasLeaf();
    }

    /** The leaves a worker without one goes for: dropped after 1200 ticks or once gone, looked for every 5 to 10 s. */
    private ChunkCoordinates leafTarget() {
        if (!forager()) return null;
        if (leafTarget != null && ++forageTargetTicks > 1200) {
            leafTarget = null;
            forageSearchTicks = 100;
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
        return leafTarget;
    }

    private void forageTick() {
        if (leafTarget == null) return;
        leaveCaravan();
        double d = getDistanceSq(leafTarget.posX + .5, leafTarget.posY + .5, leafTarget.posZ + .5);
        if (d < 4) {
            stopMoving();
            steer.face(leafTarget.posX + .5, leafTarget.posY, leafTarget.posZ + .5);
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
    }

    /** A worker without a leaf joins the nearest leaf carrier within 16 blocks that has nobody behind it. */
    private EntityLeafcutterAnt caravan() {
        if (!forager()) return null;
        if (caravanHead != null && (!caravanHead.isEntityAlive() || getDistanceSqToEntity(caravanHead) > 26 * 26))
            leaveCaravan();
        if (caravanHead == null && caravanSearchTicks == 0) {
            caravanSearchTicks = 40;
            double best = 16 * 16;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLeafcutterAnt.class, boundingBox.expand(16, 4, 16))) {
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
        return caravanHead;
    }

    private void caravanTick() {
        if (caravanHead == null) return;
        if (getDistanceSqToEntity(caravanHead) > 4) go(caravanHead.posX, caravanHead.posY, caravanHead.posZ, 1);
        else stopMoving();
    }

    /** A spot within 7 blocks to wander to every 80 to 200 ticks: open, on something solid, up 2 or down 3. */
    private double[] wanderSpot() {
        if (wanderTicks != 0) return null;
        wanderTicks = 80 + rand.nextInt(120);
        int x = MathHelper.floor_double(posX) + rand.nextInt(15) - 7,
            z = MathHelper.floor_double(posZ) + rand.nextInt(15) - 7, y = MathHelper.floor_double(posY);
        if (!worldObj.blockExists(x, y, z)) return null;
        for (int dy = 2; dy >= -3; dy--) if (worldObj.isAirBlock(x, y + dy, z) && worldObj.getBlock(x, y + dy - 1, z)
            .getMaterial()
            .blocksMovement()) return new double[] { x + .5, y + dy, z + .5 };
        return null;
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
            steer.path(x, y, z, speed);
        }
        // Without a path, and on a wall or bumping into one below its spot, it heads straight there.
        if (steer.pathDone()
            || !isQueen() && (getAttachmentFacing() != ForgeDirection.DOWN || isCollidedHorizontally && y > posY + .5))
            steer.straight(x, y, z, speed);
    }

    /** Its wall travel's climb: finishing at the spot's feet height, including the last fraction at a wall's lip. */
    public static double climbingStep(double remaining) {
        return Double.isFinite(remaining) ? Math.max(-.14, Math.min(.14, remaining)) : 0;
    }

    private double climbingMotion() {
        return moving ? climbingStep(destinationY - posY) : 0;
    }

    private double verticalIntent() {
        return moving ? Math.signum(climbingStep(destinationY - posY)) : 0;
    }

    /** It is heading away from the face it clings to. */
    private boolean awayFrom(ForgeDirection face) {
        if (!moving || face == ForgeDirection.DOWN) return false;
        return (destinationX - posX) * face.offsetX + (destinationY - posY) * face.offsetY
            + (destinationZ - posZ) * face.offsetZ < -.3;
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
        if (!worldObj.isRemote && !noAI) {
            updateHive();
            if (getAttackTarget() != null && !valid(getAttackTarget())) setAttackTarget(null);
        }
        super.onLivingUpdate();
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
        if (!worldObj.isRemote) serverTick();
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    private void serverTick() {
        if (haveBabyCooldown > 0) haveBabyCooldown--;
        if (stayOutOfHiveCountdown > 0) stayOutOfHiveCountdown--;
        if (attackCooldown > 0) attackCooldown--;
        if (forageSearchTicks > 0) forageSearchTicks--;
        if (hiveSearchTicks > 0) hiveSearchTicks--;
        if (caravanSearchTicks > 0) caravanSearchTicks--;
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
        boolean climbing = verticalIntent() != 0;
        if (!onGround && touches(ForgeDirection.UP)) next = ForgeDirection.UP;
        else if (current != ForgeDirection.DOWN && current != ForgeDirection.UP
            && touches(current)
            && !awayFrom(current)
            && (!onGround || climbing)) next = current;
        else if (!onGround || climbing) for (ForgeDirection d : new ForgeDirection[] { ForgeDirection.NORTH,
            ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST }) if (touches(d) && !awayFrom(d)) {
                next = d;
                break;
            }
        if (next != current && (attachmentTicks == 0 || next == ForgeDirection.DOWN && !touches(current))) {
            setAttachment(next);
            attachmentTicks = 4;
        }
        double intent = verticalIntent();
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
        if (!isQueen() && face != ForgeDirection.DOWN && touches(face) && !awayFrom(face) && !isInWater()) {
            if (face == ForgeDirection.UP) {
                moveFlying(strafe, forward, .08F);
                motionY = .04;
            } else {
                moveFlying(strafe, forward, .04F);
                motionX += face.offsetX * .02;
                motionZ += face.offsetZ * .02;
                motionY = noAI ? 0 : climbingMotion();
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

    /** Its legs follow how far it went, climbing counted twice. */
    @Override
    public float gaitTarget(double dx, double dy, double dz) {
        return (float) Math.sqrt(dx * dx + dy * dy * 4 + dz * dz) * 4;
    }

    private void updateGait() {
        double dx = posX - prevPosX, dy = posY - prevPosY, dz = posZ - prevPosZ;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (Math.min(1, gaitTarget(dx, dy, dz)) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    /** How a goal moves the ant; its brain's helpers steer through whichever goal is running them. */
    private interface Steer {

        /** Outside a goal nothing steers it. */
        Steer NONE = new Steer() {

            @Override
            public void path(double x, double y, double z, double speed) {}

            @Override
            public void straight(double x, double y, double z, double speed) {}

            @Override
            public void face(double x, double y, double z) {}

            @Override
            public void halt() {}

            @Override
            public boolean pathDone() {
                return true;
            }
        };

        void path(double x, double y, double z, double speed);

        void straight(double x, double y, double z, double speed);

        /** Turns its body toward a spot without moving it. */
        void face(double x, double y, double z);

        void halt();

        boolean pathDone();
    }

    /**
     * A goal running part of the ant's brain every tick, as its brain ran, while its AI is on. Its selector checks
     * whether it may go on every other tick only, so what it acts on can be gone in between.
     */
    private abstract static class AntGoal extends ModernGoal<EntityLeafcutterAnt> implements Steer {

        AntGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        abstract boolean when();

        abstract void act();

        @Override
        public final boolean canUse() {
            return !mob.noAI && when();
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.noAI && when();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public final void tick() {
            mob.steer = this;
            try {
                act();
                mob.moving = mob.destination && (!navigation().isDone() || moveControl().hasWanted());
            } finally {
                mob.steer = Steer.NONE;
            }
        }

        @Override
        public void stop() {
            mob.steer = this;
            try {
                mob.stopMoving();
            } finally {
                mob.steer = Steer.NONE;
            }
        }

        @Override
        public void path(double x, double y, double z, double speed) {
            navigation().moveTo(x, y, z, speed);
        }

        @Override
        public void straight(double x, double y, double z, double speed) {
            navigation().stop();
            moveControl().setWantedPosition(x, y, z, speed);
        }

        @Override
        public void face(double x, double y, double z) {
            double dx = x - mob.posX, dz = z - mob.posZ;
            if (dx * dx + dz * dz > .01) moveControl().face((float) Math.toDegrees(Math.atan2(dz, dx)) - 90, 0);
        }

        @Override
        public void halt() {
            navigation().stop();
            moveControl().stop();
        }

        @Override
        public boolean pathDone() {
            return navigation().isDone();
        }
    }

    /** Alex's Mobs' {@code MeleeAttackGoal}: it runs at what angered it and bites it from close by. */
    private static final class Melee extends AntGoal {

        Melee(String path) {
            super(path);
        }

        @Override
        boolean when() {
            return mob.valid(mob.getAttackTarget());
        }

        @Override
        void act() {
            if (mob.valid(mob.getAttackTarget())) mob.meleeTick();
        }
    }

    /** Alex's Mobs' {@code ReturnToHiveGoal}: a queen, or a worker with a leaf, goes into its hive. */
    private static final class ReturnToHive extends AntGoal {

        ReturnToHive(String path) {
            super(path);
        }

        @Override
        boolean when() {
            return mob.homeHive() != null;
        }

        @Override
        void act() {
            TileEntityLeafcutterAnthill hive = mob.homeHive();
            if (hive != null) mob.returnTick(hive);
        }
    }

    /** Alex's Mobs' {@code TameableAITempt}: it follows a player in sight holding its food. */
    private static final class Tempt extends AntGoal {

        private EntityPlayer player;

        Tempt(String path) {
            super(path);
        }

        @Override
        boolean when() {
            return (player = mob.tempter()) != null;
        }

        @Override
        void act() {
            if (player != null) mob.temptTick(player);
        }
    }

    /** Alex's Mobs' {@code LeafcutterAntAIForageLeaves}: a worker goes to the nearest leaves and cuts one. */
    private static final class ForageLeaves extends AntGoal {

        ForageLeaves(String path) {
            super(path);
        }

        @Override
        boolean when() {
            return mob.leafTarget() != null;
        }

        @Override
        void act() {
            mob.forageTick();
        }
    }

    /** Alex's Mobs' {@code LeafcutterAntAIFollowCaravan}: a worker without a leaf follows one carrying a leaf. */
    private static final class FollowCaravan extends AntGoal {

        FollowCaravan(String path) {
            super(path);
        }

        @Override
        boolean when() {
            return mob.caravan() != null;
        }

        @Override
        void act() {
            mob.caravanTick();
        }
    }

    /** Alex's Mobs' {@code AnimalAIWanderRanged}: it walks to a spot nearby, until there or its time is up. */
    private static final class Wander extends AntGoal {

        private double[] spot;

        Wander(String path) {
            super(path);
        }

        @Override
        boolean when() {
            return (spot = mob.wanderSpot()) != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.noAI && spot != null
                && mob.wanderTicks > 0
                && mob.getDistanceSq(spot[0], spot[1], spot[2]) > .5;
        }

        @Override
        void act() {
            if (spot != null) mob.go(spot[0], spot[1], spot[2], 1);
        }

        @Override
        public void stop() {
            spot = null;
            super.stop();
        }
    }
}
