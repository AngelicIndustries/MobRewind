/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerDispenser;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.HopMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.kangaroo.KangarooActionEvent;
import industries.angelic.mobrewind.api.kangaroo.KangarooActionEvent.Kind;
import industries.angelic.mobrewind.api.kangaroo.KangarooRegistry;
import industries.angelic.mobrewind.common.entity.ai.KangarooGoals;
import industries.angelic.mobrewind.mixins.early.minecraft.AccessorAnimalLove;

/** Hopping tameable with one durable pouch; equipped stacks are views, never a second inventory. */
public final class EntityKangaroo extends EntityTameable implements IAnimatedEntity {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /**
     * Alex's Mobs' {@code registerGoals} on Behavioral, with its foods from {@link KangarooRegistry} and its sit,
     * follow and wander commands, breeding, following and joey goals as before. It bounds as its move control has it,
     * turning on the ground and taking off once it faces where it is going, and holds still while it sits, grazes or
     * rides.
     */
    public static final Behavior<EntityKangaroo> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityKangaroo>targetSelector()
                    .add(
                        1,
                        "ownerHurtBy",
                        p -> ModernGoals.onlyWhen(EntityKangaroo::canDefend, new TargetGoals.OwnerHurtBy<>(p, NAV)))
                    .add(
                        2,
                        "ownerHurt",
                        p -> ModernGoals.onlyWhen(EntityKangaroo::canDefend, new TargetGoals.OwnerHurt<>(p, NAV)))
                    .add(
                        3,
                        "hurtBy",
                        p -> ModernGoals.onlyWhen(EntityKangaroo::canDefend, new TargetGoals.HurtBy<>(p, NAV, true)))
                    .build(),
                ModernGoals.<EntityKangaroo>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "melee", p -> new KangarooGoals.Melee(p, NAV))
                    .add(2, "breed", p -> new KangarooGoals.Breed(p, NAV))
                    .add(3, "followOwner", p -> new KangarooGoals.Follow(p, NAV))
                    .add(4, "rideParent", p -> new KangarooGoals.RideParent(p, NAV))
                    .add(
                        5,
                        "tempt",
                        p -> ModernGoals.onlyWhile(
                            EntityKangaroo::canIdle,
                            new TemptGoal<>(p, NAV, 1.2D, KangarooRegistry::tameFood, false)))
                    .add(
                        6,
                        "wander",
                        p -> ModernGoals.onlyWhile(
                            mob -> mob.canIdle() && mob.shouldMove(),
                            new AnimalAIWanderRanged<>(p, NAV, 110, 1.2D, 10, 7)))
                    .add(7, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 10.0F))
                    .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(mob -> !mob.shouldMove())))
        .walk(WalkProfile.NATURAL)
        .motor(HopMotor.bounding(EntityKangaroo::mayHop, 15.0F, mob -> {}))
        .build();

    public static final Animation ANIMATION_EAT_GRASS = Animation.create(30), ANIMATION_KICK = Animation.create(15),
        ANIMATION_PUNCH_R = Animation.create(13), ANIMATION_PUNCH_L = Animation.create(13);
    private static final UUID WEAPON_ADAPTATION = UUID.fromString("382fcf27-0e40-4552-995b-a6a57279a819");
    public float prevPouchProgress, pouchProgress, prevSitProgress, sitProgress, prevStandProgress, standProgress,
        prevTotalMovingProgress, totalMovingProgress;
    private Animation animation = NO_ANIMATION;
    private int animationTick, jumpTicks, jumpDuration, landingDelay, sitTime, maxSitTime = 75, standTime,
        maxStandTime = 75, eatCooldown, carrotFeedings, forcedAge, growthParticles;
    private int swordSlot = -1, helmetSlot = -1, chestSlot = -1;
    private boolean noAI, acting, delivering, refreshing, breedingCommit, previousGround;
    private EntityLivingBase animationVictim;
    private boolean striking, deferredKnockback;
    private double hitDeltaX, hitDeltaZ;
    public final KangarooPouch kangarooInventory;
    private final List<ItemStack> pendingReturns = new ArrayList<>();
    private final List<EntityPlayerMP> viewers = new ArrayList<>();

    public EntityKangaroo(World world) {
        super(world);
        setSize(1.65F, 1.5F);
        setScale(1);
        stepHeight = .6F;
        kangarooInventory = new KangarooPouch(this);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, (byte) 0);
        dataWatcher.addObject(22, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(22);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.5F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(4);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
    }

    public boolean isNoAI() {
        return noAI;
    }

    public boolean isStanding() {
        return (dataWatcher.getWatchableObjectByte(20) & 1) != 0;
    }

    public boolean forcedSit() {
        return (dataWatcher.getWatchableObjectByte(20) & 2) != 0;
    }

    public boolean isLeftHanded() {
        return (dataWatcher.getWatchableObjectByte(20) & 4) != 0;
    }

    public int getVisualFlag() {
        return (dataWatcher.getWatchableObjectByte(20) & 8) != 0 ? 1 : 0;
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectByte(21);
    }

    public int getPouchTick() {
        return dataWatcher.getWatchableObjectInt(22);
    }

    private void bit(int mask, boolean on) {
        byte b = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, on ? (byte) (b | mask) : (byte) (b & ~mask));
    }

    public void setStanding(boolean on) {
        bit(1, on);
    }

    public void standFor(int ticks) {
        setStanding(true);
        standTime = 0;
        maxStandTime = ticks;
    }

    public void setLeftHanded(boolean on) {
        bit(4, on);
    }

    public void setVisualFlag(int flag) {
        bit(8, flag != 0);
    }

    public void setCommand(int command) {
        command = MathHelper.clamp_int(command, 0, 2);
        dataWatcher.updateObject(21, (byte) command);
        bit(2, command == 2);
        setSitting(command == 2);
        sitTime = 0;
    }

    public void wake() {
        if (!forcedSit()) {
            setSitting(false);
            sitTime = 0;
        }
    }

    public boolean shouldMove() {
        return !noAI && !isSitting() && animation != ANIMATION_EAT_GRASS && ridingEntity == null;
    }

    public boolean canDefend() {
        return !noAI && !isChild() && !forcedSit() && isEntityAlive();
    }

    public boolean canIdle() {
        return !noAI && !acting
            && isEntityAlive()
            && !isInLove()
            && getAttackTarget() == null
            && animation == NO_ANIMATION
            && ridingEntity == null
            && !forcedSit();
    }

    public boolean isRoger() {
        return hasCustomNameTag()
            && "roger".equalsIgnoreCase(getCustomNameTag().replaceAll("(?i)\u00a7[0-9A-FK-OR]", ""));
    }

    public boolean isOwner(EntityLivingBase p) {
        return isTamed() && p != null
            && p.getUniqueID()
                .toString()
                .equals(func_152113_b());
    }

    @Override
    public boolean func_152114_e(EntityLivingBase p) {
        return isOwner(p);
    }

    @Override
    public boolean isOnSameTeam(EntityLivingBase p) {
        return p == this || isOwner(p)
            || isTamed() && p instanceof EntityTameable
                && ((EntityTameable) p).isTamed()
                && !func_152113_b().isEmpty()
                && func_152113_b().equals(((EntityTameable) p).func_152113_b())
            || super.isOnSameTeam(p);
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        return target != null && !isOnSameTeam(target);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || !isChild() && !isOnSameTeam(target)) super.setAttackTarget(target);
    }

    public void setNoAI(boolean on) {
        noAI = on;
        // The brain rests while NoAI holds.
        Hosts.setNoAI(this, on);
        if (on) {
            setAttackTarget(null);
            setRevengeTarget(null);
            setAnimation(NO_ANIMATION);
            setVisualFlag(0);
        }
    }

    public boolean mayHop() {
        return shouldMove() && onGround && landingDelay == 0;
    }

    public float getJumpCompletion(float partial) {
        return jumpDuration == 0 ? 0 : (jumpTicks + partial) / jumpDuration;
    }

    @Override
    protected void jump() {
        if (!shouldMove()) return;
        motionY = .5;
        if (isPotionActive(Potion.jump)) motionY += (getActivePotionEffect(Potion.jump).getAmplifier() + 1) * .1;
        isAirBorne = true;
        jumpDuration = 16;
        jumpTicks = 0;
        ForgeHooks.onLivingJump(this);
        if (!worldObj.isRemote) worldObj.setEntityState(this, (byte) 1);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public void moveEntityWithHeading(float side, float forward) {
        if (!shouldMove()) {
            side = forward = 0;
            moveStrafing = moveForward = 0;
        }
        super.moveEntityWithHeading(side, forward);
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityKangaroo(worldObj);
    }

    private static final class SpawnGroup implements net.minecraft.entity.IEntityLivingData {

        int count;
    }

    @Override
    public net.minecraft.entity.IEntityLivingData onSpawnWithEgg(net.minecraft.entity.IEntityLivingData data) {
        SpawnGroup group = data instanceof SpawnGroup ? (SpawnGroup) data : new SpawnGroup();
        if (group.count++ > 0 && rand.nextFloat() <= .05F) setGrowingAge(-24000);
        // Modern AgeableMob group roll, then Mob's triangular follow-range bonus and five-percent left hand.
        getEntityAttribute(SharedMonsterAttributes.followRange).applyModifier(
            new AttributeModifier("Random spawn bonus", (rand.nextDouble() - rand.nextDouble()) * .11485, 1));
        setLeftHanded(rand.nextFloat() < .05F);
        return group;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return KangarooRegistry.breedFood(stack);
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:kangaroo_idle";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    // Source has no ambient override: idle recordings play on hurt/death, not random ambient calls.
    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int value) {
        animationTick = value;
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public Animation[] getAnimations() {
        return new Animation[] { ANIMATION_EAT_GRASS, ANIMATION_KICK, ANIMATION_PUNCH_L, ANIMATION_PUNCH_R };
    }

    @Override
    public void setAnimation(Animation a) {
        if (a == animation) return;
        animation = a == null ? NO_ANIMATION : a;
        animationTick = 0;
        animationVictim = null;
        if (a == ANIMATION_KICK) standFor(30);
        else if (a == ANIMATION_PUNCH_L || a == ANIMATION_PUNCH_R) standFor(15);
    }

    public boolean canUsePouch(EntityPlayer p) {
        return p != null && p.isEntityAlive()
            && isEntityAlive()
            && !isChild()
            && isOwner(p)
            && p.worldObj == worldObj
            && p.getDistanceSqToEntity(this) <= 64
            && !inPortal;
    }

    public boolean openPouch(EntityPlayer p) {
        if (worldObj.isRemote || acting || noAI || !(p instanceof EntityPlayerMP) || !canUsePouch(p)) return false;
        acting = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(Kind.OPEN_POUCH, this, p, null))
                || !canUsePouch(p)
                || noAI) return false;
            if (riddenByEntity != null) riddenByEntity.mountEntity(null);
            EntityPlayerMP mp = (EntityPlayerMP) p;
            mp.func_146102_a(kangarooInventory);
            if (!viewers.contains(mp)) viewers.add(mp);
            dataWatcher.updateObject(22, -1);
            trace("POUCH_OPEN");
            return true;
        } finally {
            acting = false;
        }
    }

    private void updatePouchViewers() {
        boolean wasOpen = !viewers.isEmpty();
        viewers.removeIf(
            p -> !p.isEntityAlive() || !canUsePouch(p)
                || !(p.openContainer instanceof ContainerDispenser)
                || p.openContainer.inventorySlots.isEmpty()
                || ((Slot) p.openContainer.inventorySlots.get(0)).inventory != kangarooInventory);
        if (!viewers.isEmpty()) dataWatcher.updateObject(22, -1);
        else if (wasOpen) dataWatcher.updateObject(22, 10);
        else if (getPouchTick() > 0) dataWatcher.updateObject(22, getPouchTick() - 1);
    }

    public void refreshEquipment() {
        if (worldObj == null || worldObj.isRemote || kangarooInventory == null || refreshing) return;
        refreshing = true;
        try {
            swordSlot = helmetSlot = chestSlot = -1;
            double bestWeapon = 0;
            int bestHelmet = 0, bestChest = 0;
            for (int i = 0; i < 9; i++) {
                ItemStack s = kangarooInventory.getStackInSlot(i);
                if (s == null || s.stackSize <= 0) continue;
                double attack = KangarooRegistry.weaponBonus(s);
                if (attack > bestWeapon) {
                    bestWeapon = attack;
                    swordSlot = i;
                }
                if (!isChild()) {
                    if (helmetSlot < 0 && s.getItem()
                        .isValidArmor(s, 0, this)) helmetSlot = i;
                    if (s.getItem() instanceof ItemArmor) {
                        ItemArmor armor = (ItemArmor) s.getItem();
                        if (armor.armorType == 0 && armor.damageReduceAmount > bestHelmet) {
                            bestHelmet = armor.damageReduceAmount;
                            helmetSlot = i;
                        }
                        if (armor.armorType == 1 && armor.damageReduceAmount > bestChest) {
                            bestChest = armor.damageReduceAmount;
                            chestSlot = i;
                        }
                    }
                }
            }
            super.setCurrentItemOrArmor(0, kangarooInventory.getStackInSlot(swordSlot));
            super.setCurrentItemOrArmor(1, null);
            super.setCurrentItemOrArmor(2, null);
            super.setCurrentItemOrArmor(3, kangarooInventory.getStackInSlot(chestSlot));
            super.setCurrentItemOrArmor(4, kangarooInventory.getStackInSlot(helmetSlot));
            IAttributeInstance damage = getEntityAttribute(SharedMonsterAttributes.attackDamage);
            double delta = KangarooRegistry.weaponBonus(getHeldItem())
                - KangarooRegistry.legacyWeaponBonus(getHeldItem());
            AttributeModifier old = damage.getModifier(WEAPON_ADAPTATION);
            if (old != null && Math.abs(old.getAmount() - delta) > .00001) {
                damage.removeModifier(old);
                old = null;
            }
            if (old == null && Math.abs(delta) > .00001) damage.applyModifier(
                new AttributeModifier(WEAPON_ADAPTATION, "Modern kangaroo weapon", delta, 0).setSaved(false));
        } finally {
            refreshing = false;
        }
    }

    @Override
    public void setCurrentItemOrArmor(int slot, ItemStack stack) {
        if (worldObj == null || worldObj.isRemote || kangarooInventory == null || refreshing) {
            super.setCurrentItemOrArmor(slot, stack);
            return;
        }
        int index = slot == 0 ? swordSlot : slot == 3 ? chestSlot : slot == 4 ? helmetSlot : -1;
        if (index < 0 && stack != null) for (int i = 0; i < 9; i++) if (kangarooInventory.getStackInSlot(i) == null) {
            index = i;
            break;
        }
        if (index >= 0) kangarooInventory.setInventorySlotContents(index, stack);
        else if (stack != null) pendingReturns.add(stack.copy());
    }

    private void wear(int slot, ItemStack expected) {
        if (expected == null || !expected.isItemStackDamageable() || getEquipmentInSlot(slot) != expected) return;
        int index = slot == 0 ? swordSlot : slot == 3 ? chestSlot : helmetSlot;
        if (index < 0 || kangarooInventory.getStackInSlot(index) != expected) return;
        expected.damageItem(1, this);
        if (expected.stackSize <= 0 && kangarooInventory.getStackInSlot(index) == expected)
            kangarooInventory.setInventorySlotContents(index, null);
        refreshEquipment();
    }

    @Override
    protected float applyArmorCalculations(DamageSource source, float damage) {
        if (hasSpecialArmor()) {
            ItemStack[] armor = { null, null, getEquipmentInSlot(3), getEquipmentInSlot(4) };
            ItemStack chest = armor[2], helmet = armor[3];
            float result = net.minecraftforge.common.ISpecialArmor.ArmorProperties
                .ApplyArmor(this, armor, source, damage);
            if (chest != null && armor[2] == null && getEquipmentInSlot(3) == chest) setCurrentItemOrArmor(3, null);
            if (helmet != null && armor[3] == null && getEquipmentInSlot(4) == helmet) setCurrentItemOrArmor(4, null);
            return result;
        }
        if (source.isUnblockable()) return damage;
        return industries.angelic.mobrewind.common.event.SpikedTurtleShellHandler.mobArmor(this, damage);
    }

    private boolean hasSpecialArmor() {
        return getEquipmentInSlot(3) != null
            && getEquipmentInSlot(3).getItem() instanceof net.minecraftforge.common.ISpecialArmor
            || getEquipmentInSlot(4) != null
                && getEquipmentInSlot(4).getItem() instanceof net.minecraftforge.common.ISpecialArmor;
    }

    public int getCarrotFeedings() {
        return carrotFeedings;
    }

    public int pendingReturnCount() {
        return pendingReturns.size();
    }

    private boolean canFollowTeleport(EntityLivingBase owner) {
        return owner != null && isOwner(owner)
            && owner.isEntityAlive()
            && owner.worldObj == worldObj
            && isEntityAlive()
            && !noAI
            && getCommand() == 1
            && !isInLove()
            && getAttackTarget() == null
            && ridingEntity == null
            && !getLeashed()
            && getDistanceSqToEntity(owner) >= 144;
    }

    private boolean safeFollowDestination(double x, double y, double z) {
        int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y) - 1, bz = MathHelper.floor_double(z);
        if (!worldObj.blockExists(bx, by, bz) || worldObj.getBlock(bx, by, bz)
            .getMaterial() == Material.leaves
            || !worldObj.isSideSolid(bx, by, bz, net.minecraftforge.common.util.ForgeDirection.UP)) return false;
        net.minecraft.util.AxisAlignedBB box = boundingBox
            .getOffsetBoundingBox(x - posX, y - boundingBox.minY, z - posZ);
        return worldObj.checkNoEntityCollision(box, this) && worldObj.getCollidingBoundingBoxes(this, box)
            .isEmpty() && !worldObj.isAnyLiquid(box);
    }

    public boolean teleportToOwner(EntityLivingBase owner) {
        if (worldObj.isRemote || acting || !canFollowTeleport(owner)) return false;
        acting = true;
        try {
            for (int i = 0; i < 10; i++) {
                int dx = rand.nextInt(7) - 3, dz = rand.nextInt(7) - 3;
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                double x = MathHelper.floor_double(owner.posX) + dx + .5,
                    y = MathHelper.floor_double(owner.boundingBox.minY) + rand.nextInt(3) - 1,
                    z = MathHelper.floor_double(owner.posZ) + dz + .5;
                if (!safeFollowDestination(x, y, z)) continue;
                if (MinecraftForge.EVENT_BUS.post(
                    new KangarooActionEvent(
                        Kind.TELEPORT,
                        this,
                        owner,
                        null,
                        MathHelper.floor_double(x),
                        MathHelper.floor_double(y),
                        MathHelper.floor_double(z))))
                    return false;
                net.minecraftforge.event.entity.living.EnderTeleportEvent event = new net.minecraftforge.event.entity.living.EnderTeleportEvent(
                    this,
                    x,
                    y,
                    z,
                    0);
                if (MinecraftForge.EVENT_BUS.post(event)) return false;
                if (!canFollowTeleport(owner) || !Double.isFinite(event.targetX)
                    || !Double.isFinite(event.targetY)
                    || !Double.isFinite(event.targetZ)
                    || owner.getDistanceSq(event.targetX, event.targetY, event.targetZ) > 36
                    || !safeFollowDestination(event.targetX, event.targetY, event.targetZ)) return false;
                setPositionAndUpdate(event.targetX, event.targetY, event.targetZ);
                trace("FOLLOW_TELEPORT");
                return true;
            }
            return false;
        } finally {
            acting = false;
        }
    }

    public int loveTime() {
        return ((AccessorAnimalLove) (Object) this).mobrewind$getLoveTime();
    }

    private void restoreLove(int value) {
        ((AccessorAnimalLove) (Object) this).mobrewind$setLoveTime(value);
    }

    private static ItemStack remainder(ItemStack input) {
        ItemStack one = input.copy();
        one.stackSize = 1;
        // Vanilla ItemSoup returns its bowl only from onEaten, not Forge's crafting-container hook.
        if (one.getItem() == net.minecraft.init.Items.mushroom_stew)
            return new ItemStack(net.minecraft.init.Items.bowl);
        return one.getItem()
            .hasContainerItem(one)
                ? one.getItem()
                    .getContainerItem(one)
                : null;
    }

    private void queueReturn(ItemStack stack) {
        if (stack != null && stack.stackSize > 0) pendingReturns.add(stack.copy());
    }

    private boolean freshHeld(EntityPlayer p, int slot, ItemStack ref, ItemStack before, boolean creative) {
        return isEntityAlive() && !noAI
            && p.isEntityAlive()
            && p.worldObj == worldObj
            && getDistanceSqToEntity(p) <= 64
            && p.inventory.currentItem == slot
            && p.inventory.getStackInSlot(slot) == ref
            && ItemStack.areItemStacksEqual(ref, before)
            && p.capabilities.isCreativeMode == creative;
    }

    @Override
    public boolean interact(EntityPlayer p) {
        ItemStack stack = p.getHeldItem();
        if (stack != null && stack.getItem() == Items.name_tag && stack.hasDisplayName()) return false;
        boolean tame = !isTamed() && KangarooRegistry.tameFood(stack);
        boolean breed = isBreedingItem(stack) && (isChild() || getGrowingAge() == 0 && !isInLove());
        boolean heal = isTamed() && getHealth() < getMaxHealth() && KangarooRegistry.nutrition(stack) > 0;
        if (!tame && !breed && !heal) {
            if (isOwner(p) && !isBreedingItem(stack)) {
                if (p.isSneaking()) return isChild() || worldObj.isRemote || openPouch(p);
                if (worldObj.isRemote) return true;
                if (acting || noAI) return false;
                acting = true;
                try {
                    int oldCommand = getCommand(), slot = p.inventory.currentItem;
                    ItemStack before = stack == null ? null : stack.copy();
                    if (MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(Kind.COMMAND, this, p, before))
                        || !isOwner(p)
                        || !isEntityAlive()
                        || noAI
                        || getCommand() != oldCommand
                        || !p.isEntityAlive()
                        || p.worldObj != worldObj
                        || p.inventory.currentItem != slot
                        || p.getHeldItem() != stack
                        || !ItemStack.areItemStacksEqual(stack, before)
                        || getDistanceSqToEntity(p) > 64) return false;
                    setCommand((oldCommand + 1) % 3);
                    p.addChatMessage(
                        new net.minecraft.util.ChatComponentTranslation(
                            "entity.mobrewind.command_" + getCommand(),
                            getCommandSenderName()));
                    return true;
                } finally {
                    acting = false;
                }
            }
            return super.interact(p);
        }
        if (acting || noAI || delivering || !pendingReturns.isEmpty()) return false;
        if (worldObj.isRemote) return true;
        int slot = p.inventory.currentItem, age = getGrowingAge(), love = loveTime(), carrots = carrotFeedings;
        float health = getHealth();
        boolean wasTame = isTamed(), creative = p.capabilities.isCreativeMode;
        String owner = func_152113_b();
        ItemStack before = stack.copy();
        acting = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(tame ? Kind.TAME : Kind.FEED, this, p, before)))
                return false;
            if (!freshHeld(p, slot, stack, before, creative)) return false;
            boolean succeeds = tame && (carrots + 1 > 15 || carrots + 1 > 10 && rand.nextBoolean());
            // Legacy Forge has no AnimalTameEvent; the species TAME hook above protects payment and ownership.
            ItemStack container = creative ? null : remainder(before);
            if (!freshHeld(p, slot, stack, before, creative) || getGrowingAge() != age
                || loveTime() != love
                || getHealth() != health
                || isTamed() != wasTame
                || !func_152113_b().equals(owner)
                || carrotFeedings != carrots
                || tame && !KangarooRegistry.tameFood(before)
                || breed && !isBreedingItem(before)
                || !tame && !breed && KangarooRegistry.nutrition(before) <= 0) return false;
            if (!creative) {
                ItemStack left = stack.copy();
                left.stackSize--;
                p.inventory.setInventorySlotContents(slot, left.stackSize > 0 ? left : null);
                p.inventory.markDirty();
                queueReturn(container);
            }
            if (tame) {
                carrotFeedings++;
                if (succeeds) {
                    setTamed(true);
                    func_152115_b(
                        p.getUniqueID()
                            .toString());
                    setAttackTarget(null);
                    setRevengeTarget(null);
                }
                worldObj.setEntityState(this, (byte) (succeeds ? 7 : 6));
                playSound("mob.horse.eat", 1, getSoundPitch());
                trace("CARROT_PAID");
            } else if (breed) {
                if (age < 0) {
                    int gain = (int) ((-age / 20) * .1F) * 20;
                    setGrowingAge(Math.min(0, age + gain));
                    forcedAge += getGrowingAge() - age;
                    if (getGrowingAge() == 0) setGrowingAge(forcedAge);
                    worldObj.setEntityState(this, (byte) 70);
                } else {
                    func_146082_f(p);
                    wake();
                }
            } else {
                heal(KangarooRegistry.nutrition(before));
                playSound("mob.horse.eat", 1, getSoundPitch());
            }
            return true;
        } finally {
            acting = false;
        }
    }

    public boolean eatFromPouch() {
        if (worldObj.isRemote || noAI
            || acting
            || delivering
            || !isTamed()
            || !isEntityAlive()
            || getHealth() >= getMaxHealth()
            || !pendingReturns.isEmpty()) return false;
        int slot = -1;
        for (int i = 0; i < 9; i++) if (KangarooRegistry.nutrition(kangarooInventory.getStackInSlot(i)) > 0) slot = i;
        if (slot < 0) return false;
        ItemStack ref = kangarooInventory.getStackInSlot(slot), before = ref.copy();
        float hp = getHealth();
        String owner = func_152113_b();
        acting = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(Kind.FEED, this, this, before))) return false;
            ItemStack container = remainder(before);
            if (!isEntityAlive() || noAI
                || !isTamed()
                || getHealth() != hp
                || !func_152113_b().equals(owner)
                || kangarooInventory.getStackInSlot(slot) != ref
                || !ItemStack.areItemStacksEqual(ref, before)
                || !pendingReturns.isEmpty()) return false;
            ItemStack left = ref.copy();
            left.stackSize--;
            kangarooInventory.setInventorySlotContents(slot, left.stackSize > 0 ? left : null);
            queueReturn(container);
            heal(KangarooRegistry.nutrition(before) * 2);
            playSound("random.eat", 1, getSoundPitch());
            if (worldObj instanceof net.minecraft.world.WorldServer)
                ((net.minecraft.world.WorldServer) worldObj).func_147487_a(
                    "iconcrack_" + net.minecraft.item.Item.getIdFromItem(before.getItem())
                        + "_"
                        + before.getItemDamage(),
                    posX,
                    posY + height * .65,
                    posZ,
                    7,
                    width * .35,
                    height * .2,
                    width * .35,
                    .02);
            trace("POUCH_FOOD_PAID");
            return true;
        } finally {
            acting = false;
        }
    }

    public boolean readyToBreed() {
        return !worldObj.isRemote && !noAI
            && !acting
            && !breedingCommit
            && isEntityAlive()
            && getGrowingAge() == 0
            && isInLove()
            && !forcedSit()
            && getAttackTarget() == null
            && animation == NO_ANIMATION;
    }

    private boolean breedingValid(EntityKangaroo mate) {
        return isEntityAlive() && mate.isEntityAlive()
            && mate.worldObj == worldObj
            && !noAI
            && !mate.noAI
            && getGrowingAge() == 0
            && mate.getGrowingAge() == 0
            && isInLove()
            && mate.isInLove()
            && !forcedSit()
            && !mate.forcedSit()
            && getAttackTarget() == null
            && mate.getAttackTarget() == null
            && animation == NO_ANIMATION
            && mate.animation == NO_ANIMATION
            && getDistanceSqToEntity(mate) < 9
            && canEntityBeSeen(mate);
    }

    public boolean breedWith(EntityKangaroo mate) {
        if (mate == null || mate == this || !readyToBreed() || !mate.readyToBreed() || !breedingValid(mate))
            return false;
        breedingCommit = mate.breedingCommit = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(Kind.BREED, this, mate, null))
                || !breedingValid(mate)) return false;
            EntityKangaroo child = new EntityKangaroo(worldObj);
            child.setGrowingAge(-24000);
            child.setPosition(posX, posY, posZ);
            if (!worldObj.getCollidingBoundingBoxes(child, child.boundingBox)
                .isEmpty()) return false;
            int aLove = loveTime(), bLove = mate.loveTime();
            EntityPlayer breeder = func_146083_cb() != null ? func_146083_cb() : mate.func_146083_cb();
            setGrowingAge(6000);
            mate.setGrowingAge(6000);
            resetInLove();
            mate.resetInLove();
            if (!worldObj.spawnEntityInWorld(child)) {
                child.setDead();
                if (isEntityAlive() && getGrowingAge() == 6000 && !isInLove()) {
                    setGrowingAge(0);
                    restoreLove(aLove);
                }
                if (mate.isEntityAlive() && mate.getGrowingAge() == 6000 && !mate.isInLove()) {
                    mate.setGrowingAge(0);
                    mate.restoreLove(bLove);
                }
                return false;
            }
            if (breeder != null) breeder.triggerAchievement(net.minecraft.stats.StatList.field_151186_x);
            worldObj.setEntityState(this, (byte) 18);
            if (worldObj.getGameRules()
                .getGameRuleBooleanValue("doMobLoot"))
                worldObj.spawnEntityInWorld(
                    new net.minecraft.entity.item.EntityXPOrb(worldObj, posX, posY, posZ, 1 + rand.nextInt(7)));
            trace("BIRTH");
            return true;
        } finally {
            breedingCommit = mate.breedingCommit = false;
        }
    }

    public boolean canCarryBaby(EntityKangaroo baby) {
        return baby != null && baby != this
            && isEntityAlive()
            && !isChild()
            && !noAI
            && riddenByEntity == null
            && getPouchTick() == 0
            && viewers.isEmpty()
            && baby.isEntityAlive()
            && baby.isChild()
            && !baby.noAI
            && baby.ridingEntity == null
            && baby.worldObj == worldObj;
    }

    public boolean enterPouch(EntityKangaroo parent) {
        if (worldObj.isRemote || acting
            || parent == null
            || parent.acting
            || !parent.canCarryBaby(this)
            || getDistanceSqToEntity(parent) >= 4
            || !canEntityBeSeen(parent)) return false;
        acting = parent.acting = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(Kind.MOUNT, parent, this, null))
                || !parent.canCarryBaby(this)
                || getDistanceSqToEntity(parent) >= 4
                || !canEntityBeSeen(parent)) return false;
            setAnimation(NO_ANIMATION);
            mountEntity(parent);
            return ridingEntity == parent;
        } finally {
            acting = parent.acting = false;
        }
    }

    @Override
    public double getMountedYOffset() {
        return height * .35F;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    public boolean canReach(EntityLivingBase v) {
        return v != null && v.worldObj == worldObj
            && v.isEntityAlive()
            && !isOnSameTeam(v)
            && !(v instanceof EntityPlayer && ((EntityPlayer) v).capabilities.disableDamage)
            && getDistanceToEntity(v) < width + v.width + 1
            && canEntityBeSeen(v);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (worldObj.isRemote || acting
            || !canDefend()
            || animation != NO_ANIMATION
            || !(target instanceof EntityLivingBase)
            || !canReach((EntityLivingBase) target)) return false;
        setAnimation(
            rand.nextBoolean() ? ANIMATION_KICK
                : getHeldItem() != null ? isLeftHanded() ? ANIMATION_PUNCH_L : ANIMATION_PUNCH_R
                    : rand.nextBoolean() ? ANIMATION_PUNCH_L : ANIMATION_PUNCH_R);
        animationVictim = (EntityLivingBase) target;
        wake();
        return true;
    }

    /** Defer the normal hit impulse so source special-before-normal ordering commits only on accepted damage. */
    public boolean deferStrikeKnockback(EntityLivingBase victim, double dx, double dz) {
        if (!striking || victim != animationVictim) return false;
        deferredKnockback = true;
        hitDeltaX = dx;
        hitDeltaZ = dz;
        return true;
    }

    private void strike() {
        EntityLivingBase v = animationVictim;
        if (acting || !canDefend() || v != getAttackTarget() || !canReach(v)) return;
        acting = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(Kind.HIT, this, v, getHeldItem())) || !canDefend()
                || v != animationVictim
                || v != getAttackTarget()
                || !canReach(v)) return;
            RejectedMobHitState state = new RejectedMobHitState(v);
            int love = v instanceof EntityAnimal ? ((AccessorAnimalLove) (Object) v).mobrewind$getLoveTime() : 0;
            ItemStack weapon = getHeldItem();
            float health = v.getHealth() + v.getAbsorptionAmount();
            float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue()
                + net.minecraft.enchantment.EnchantmentHelper.getEnchantmentModifierLiving(this, v);
            striking = true;
            deferredKnockback = false;
            boolean accepted;
            try {
                accepted = v.attackEntityFrom(DamageSource.causeMobDamage(this), damage)
                    && v.getHealth() + v.getAbsorptionAmount() < health;
            } finally {
                striking = false;
            }
            if (!accepted) {
                state.restore();
                if (love > 0 && !((EntityAnimal) v).isInLove())
                    ((AccessorAnimalLove) (Object) v).mobrewind$setLoveTime(love);
                return;
            }
            if (!canDefend() || v != animationVictim || v != getAttackTarget()) return;
            wear(0, weapon);
            if (!canReach(v)) return;
            float yaw = rotationYaw + (animation == ANIMATION_PUNCH_R ? -90 : animation == ANIMATION_PUNCH_L ? 90 : 0);
            double radians = Math.toRadians(yaw);
            ModernKnockback.apply(v, -Math.sin(radians), Math.cos(radians), animation == ANIMATION_KICK ? 1.3F : .85F);
            if (deferredKnockback) ModernKnockback.apply(v, -hitDeltaX, -hitDeltaZ, .4);
            int knockback = net.minecraft.enchantment.EnchantmentHelper.getKnockbackModifier(this, v);
            if (knockback > 0) {
                ModernKnockback.apply(
                    v,
                    -Math.sin(Math.toRadians(rotationYaw)),
                    Math.cos(Math.toRadians(rotationYaw)),
                    knockback * .5);
                motionX *= .6;
                motionZ *= .6;
            }
            int fire = net.minecraft.enchantment.EnchantmentHelper.getFireAspectModifier(this);
            if (fire > 0) v.setFire(fire * 4);
            net.minecraft.enchantment.EnchantmentHelper.func_151384_a(v, this);
            net.minecraft.enchantment.EnchantmentHelper.func_151385_b(this, v);
            trace("HIT");
        } finally {
            acting = striking = deferredKnockback = false;
        }
    }

    public boolean drownRetaliator(EntityLivingBase v) {
        if (worldObj.isRemote || acting
            || !canDefend()
            || v == null
            || v != getAttackTarget()
            || v != getAITarget()
            || !v.isInWater()
            || !canReach(v)
            || getDistanceToEntity(v) >= width + 1) return false;
        acting = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(Kind.DROWN, this, v, null)) || !canDefend()
                || v != getAttackTarget()
                || v != getAITarget()
                || !v.isInWater()
                || !canReach(v)
                || getDistanceToEntity(v) >= width + 1) return false;
            v.motionY -= .09;
            v.velocityChanged = true;
            v.setAir(Math.max(-19, v.getAir() - 30));
            trace("DROWN");
            return true;
        } finally {
            acting = false;
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall) return false;
        RejectedMobHitState state = new RejectedMobHitState(this);
        int love = loveTime();
        float health = getHealth() + getAbsorptionAmount();
        ItemStack helmet = getEquipmentInSlot(4), chest = getEquipmentInSlot(3);
        boolean special = hasSpecialArmor();
        boolean accepted = super.attackEntityFrom(source, amount) && getHealth() + getAbsorptionAmount() < health;
        if (!accepted) {
            state.restore();
            if (!isInLove()) restoreLove(love);
        } else {
            if (!special) {
                wear(4, helmet);
                wear(3, chest);
            }
            wake();
            if (isChild() && source.getEntity() instanceof EntityLivingBase
                && !isOnSameTeam((EntityLivingBase) source.getEntity()))
                for (Object o : worldObj.getEntitiesWithinAABB(EntityKangaroo.class, boundingBox.expand(32, 10, 32))) {
                    EntityKangaroo adult = (EntityKangaroo) o;
                    if (adult.canDefend() && !adult.isOnSameTeam((EntityLivingBase) source.getEntity()))
                        adult.setRevengeTarget((EntityLivingBase) source.getEntity());
                }
        }
        return accepted;
    }

    private void graze() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY) - 1,
            z = MathHelper.floor_double(posZ);
        if (acting || noAI
            || !isEntityAlive()
            || getHealth() >= getMaxHealth()
            || worldObj.getBlock(x, y, z) != Blocks.grass
            || !worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing"))
            return;
        acting = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(Kind.GRAZE, this, null, null, x, y, z)) || noAI
                || !isEntityAlive()
                || animation != ANIMATION_EAT_GRASS
                || getHealth() >= getMaxHealth()
                || MathHelper.floor_double(posX) != x
                || MathHelper.floor_double(boundingBox.minY) - 1 != y
                || MathHelper.floor_double(posZ) != z
                || worldObj.getBlock(x, y, z) != Blocks.grass
                || !worldObj.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing"))
                return;
            if (worldObj.setBlock(x, y, z, Blocks.dirt, 0, 3)) {
                heal(6);
                worldObj.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(Blocks.grass));
                trace("GRAZE");
            }
        } finally {
            acting = false;
        }
    }

    private void deliverReturns() {
        if (acting || delivering || !isEntityAlive()) return;
        delivering = true;
        try {
            for (int i = 0; i < 9 && !pendingReturns.isEmpty(); i++) {
                ItemStack before = pendingReturns.get(0);
                EntityItem out = new EntityItem(worldObj, posX, posY + .25, posZ, before.copy());
                out.delayBeforeCanPickup = 10;
                if (!worldObj.spawnEntityInWorld(out)) {
                    out.setDead();
                    break;
                }
                if (!pendingReturns.isEmpty() && pendingReturns.get(0) == before) pendingReturns.remove(0);
            }
        } finally {
            delivering = false;
        }
    }

    @Override
    public void onLivingUpdate() {
        if (!worldObj.isRemote) {
            if (landingDelay > 0) landingDelay--;
            if (onGround && !previousGround) {
                landingDelay = 2;
                setJumping(false);
            }
            previousGround = onGround;
        }
        super.onLivingUpdate();
        prevSitProgress = sitProgress;
        prevStandProgress = standProgress;
        prevPouchProgress = pouchProgress;
        prevTotalMovingProgress = totalMovingProgress;
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() ? 1 : -1), 0, 5);
        standProgress = MathHelper.clamp_float(standProgress + (isStanding() ? 1 : -1), 0, 5);
        pouchProgress = MathHelper.clamp_float(pouchProgress + (getPouchTick() != 0 ? 1 : -1), 0, 5);
        boolean moving = motionX * motionX + motionY * motionY + motionZ * motionZ > .03;
        totalMovingProgress = MathHelper.clamp_float(totalMovingProgress + (moving ? 1 : -1), 0, 5);
        if (jumpDuration > 0 && ++jumpTicks >= jumpDuration) {
            jumpDuration = jumpTicks = 0;
            setJumping(false);
        }
        if (!worldObj.isRemote) {
            updatePouchViewers();
            deliverReturns();
            if (!noAI) {
                if (isStanding() && ++standTime > maxStandTime) {
                    setStanding(false);
                    standTime = 0;
                    maxStandTime = 75 + rand.nextInt(50);
                }
                if (isSitting() && !forcedSit() && ++sitTime > maxSitTime) {
                    setSitting(false);
                    sitTime = 0;
                    maxSitTime = 75 + rand.nextInt(50);
                }
                if (canIdle() && !isSitting() && !isStanding() && moveForward == 0) {
                    if (getCommand() != 1 && rand.nextInt(1500) == 0) {
                        setSitting(true);
                        sitTime = 0;
                        maxSitTime = 500 + rand.nextInt(350);
                    } else if (rand.nextInt(1500) == 0) standFor(75 + rand.nextInt(50));
                    else if (!moving
                        && (rand.nextInt(180) == 0 || getHealth() < getMaxHealth() && rand.nextInt(40) == 0)
                        && worldObj.getBlock(
                            MathHelper.floor_double(posX),
                            MathHelper.floor_double(boundingBox.minY) - 1,
                            MathHelper.floor_double(posZ)) == Blocks.grass)
                        setAnimation(ANIMATION_EAT_GRASS);
                }
                if (!forcedSit() && isSitting() && (getAttackTarget() != null || isStanding() || isInLove())) wake();
                if (forcedSit()) setSitting(true);
                if (animation == ANIMATION_EAT_GRASS && animationTick == 20) graze();
                if ((animation == ANIMATION_KICK && animationTick == 8)
                    || (animation == ANIMATION_PUNCH_L || animation == ANIMATION_PUNCH_R) && animationTick == 6)
                    strike();
                if (eatCooldown > 0) eatCooldown--;
                if (isTamed() && getHealth() < getMaxHealth() && eatCooldown == 0) {
                    eatCooldown = 20 + rand.nextInt(40);
                    eatFromPouch();
                }
                if (riddenByEntity instanceof EntityKangaroo && ((EntityKangaroo) riddenByEntity).isChild()) {
                    dataWatcher.updateObject(22, 10);
                    standFor(25);
                }
            }
            if (isChild()) setAttackTarget(null);
            if (ridingEntity instanceof EntityKangaroo && !isChild()) mountEntity(null);
            // Tiny nine-slot scan also notices vanilla container merges that mutate an existing stack in place.
            refreshEquipment();
            if (ticksExisted % 20 == 0 && ticksExisted < 3000) trace("TICK");
        } else if (growthParticles > 0 && growthParticles-- % 4 == 0) worldObj.spawnParticle(
            "happyVillager",
            posX + (rand.nextDouble() - .5) * width,
            posY + rand.nextDouble() * height,
            posZ + (rand.nextDouble() - .5) * width,
            0,
            0,
            0);
        if (ridingEntity instanceof EntityKangaroo && isChild()) {
            EntityKangaroo parent = (EntityKangaroo) ridingEntity;
            prevRotationYaw = rotationYaw = prevRenderYawOffset = renderYawOffset = prevRotationYawHead = rotationYawHead = parent.renderYawOffset;
            limbSwing = limbSwingAmount = prevLimbSwingAmount = 0;
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == 1) {
            jumpDuration = 16;
            jumpTicks = 0;
        } else if (state == 70) growthParticles = 40;
        else super.handleHealthUpdate(state);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        int rolls = industries.angelic.mobrewind.config.MobConfig.kangarooSpawnRolls;
        return (rolls <= 0 || rand.nextInt(rolls) == 0) && KangarooRegistry.spawnBase(worldObj, x, y - 1, z)
            && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    private void drop(ItemStack stack) {
        if (stack != null && stack.stackSize > 0
            && !MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(Kind.DROP, this, null, stack)))
            entityDropItem(stack.copy(), 0);
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        if (isChild()) return;
        drop(
            new ItemStack(
                industries.angelic.mobrewind.common.item.ModItems.KANGAROO_HIDE,
                rand.nextInt(3) + Math.round(rand.nextFloat() * looting)));
        drop(
            new ItemStack(
                isBurning() ? industries.angelic.mobrewind.common.item.ModItems.COOKED_KANGAROO_MEAT
                    : industries.angelic.mobrewind.common.item.ModItems.KANGAROO_MEAT,
                1 + rand.nextInt(2) + Math.round(rand.nextFloat() * looting)));
    }

    @Override
    protected void dropEquipment(boolean player, int looting) {
        if (acting) return;
        acting = true;
        try {
            // Never call super: native equipment aliases these very same paid pouch stacks.
            for (int i = 0; i < 9; i++) {
                ItemStack stack = kangarooInventory.getStackInSlot(i);
                if (stack == null) continue;
                ItemStack before = stack.copy();
                if (MinecraftForge.EVENT_BUS.post(new KangarooActionEvent(Kind.DROP, this, null, before))
                    || kangarooInventory.getStackInSlot(i) != stack
                    || !ItemStack.areItemStacksEqual(stack, before)) continue;
                kangarooInventory.setInventorySlotContents(i, null);
                entityDropItem(before, 0);
            }
            List<ItemStack> returns = new ArrayList<>(pendingReturns);
            pendingReturns.clear();
            for (ItemStack s : returns) drop(s);
        } finally {
            acting = false;
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("NoAI", noAI);
        n.setBoolean("Standing", isStanding());
        n.setBoolean("LeftHanded", isLeftHanded());
        n.setInteger("Command", getCommand());
        n.setInteger("CarrotFeedings", carrotFeedings);
        n.setInteger("ForcedAge", forcedAge);
        n.setInteger("SitTime", sitTime);
        n.setInteger("MaxSitTime", maxSitTime);
        n.setInteger("StandTime", standTime);
        n.setInteger("MaxStandTime", maxStandTime);
        n.setInteger("EatCooldown", eatCooldown);
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < 9; i++) if (kangarooInventory.getStackInSlot(i) != null) {
            NBTTagCompound entry = kangarooInventory.getStackInSlot(i)
                .writeToNBT(new NBTTagCompound());
            entry.setByte("Slot", (byte) i);
            items.appendTag(entry);
        }
        n.setTag("PouchItems", items);
        NBTTagList returns = new NBTTagList();
        for (ItemStack s : pendingReturns) returns.appendTag(s.writeToNBT(new NBTTagCompound()));
        n.setTag("PendingReturns", returns);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setCommand(n.getInteger("Command"));
        setSitting(n.getBoolean("Sitting") || forcedSit());
        setStanding(n.getBoolean("Standing"));
        setLeftHanded(n.getBoolean("LeftHanded"));
        carrotFeedings = MathHelper.clamp_int(n.getInteger("CarrotFeedings"), 0, 16);
        forcedAge = MathHelper.clamp_int(n.getInteger("ForcedAge"), 0, 24000);
        maxSitTime = MathHelper.clamp_int(n.getInteger("MaxSitTime"), 0, 849);
        sitTime = MathHelper.clamp_int(n.getInteger("SitTime"), 0, maxSitTime);
        maxStandTime = MathHelper.clamp_int(n.getInteger("MaxStandTime"), 0, 124);
        standTime = MathHelper.clamp_int(n.getInteger("StandTime"), 0, maxStandTime);
        eatCooldown = MathHelper.clamp_int(n.getInteger("EatCooldown"), 0, 59);
        refreshing = true;
        try {
            for (int i = 0; i < 9; i++) kangarooInventory.setInventorySlotContents(i, null);
            NBTTagList items = n.getTagList("PouchItems", 10);
            for (int i = 0; i < items.tagCount(); i++) {
                NBTTagCompound entry = items.getCompoundTagAt(i);
                int slot = entry.getByte("Slot") & 255;
                if (slot < 9) kangarooInventory.setInventorySlotContents(slot, ItemStack.loadItemStackFromNBT(entry));
            }
        } finally {
            refreshing = false;
        }
        pendingReturns.clear();
        NBTTagList returns = n.getTagList("PendingReturns", 10);
        for (int i = 0; i < returns.tagCount(); i++)
            queueReturn(ItemStack.loadItemStackFromNBT(returns.getCompoundTagAt(i)));
        setAnimation(NO_ANIMATION);
        setAttackTarget(null);
        setRevengeTarget(null);
        setVisualFlag(0);
        dataWatcher.updateObject(22, 0);
        setNoAI(n.getBoolean("NoAI"));
        refreshEquipment();
    }

    private void trace(String event) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("KangarooTrace"))
            MobRewind.LOG.info(
                "[KangarooTrace] {} id={} tick={} pos={},{},{} yaw={} body={} motion={},{},{} hp={} sit={} stand={} clip={} jump={}/{} land={} water={} command={} pouch={} carrots={}",
                event,
                getEntityId(),
                ticksExisted,
                posX,
                posY,
                posZ,
                rotationYaw,
                renderYawOffset,
                motionX,
                motionY,
                motionZ,
                getHealth(),
                isSitting(),
                isStanding(),
                animationTick,
                jumpTicks,
                jumpDuration,
                landingDelay,
                isInWater(),
                getCommand(),
                getPouchTick(),
                carrotFeedings);
    }
}
