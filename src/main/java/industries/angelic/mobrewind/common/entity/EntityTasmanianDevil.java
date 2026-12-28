/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.tasmanian.TasmanianActionEvent;
import industries.angelic.mobrewind.api.tasmanian.TasmanianActionEvent.Kind;
import industries.angelic.mobrewind.api.tasmanian.TasmanianRegistry;

/** Small untameable predator with protected food/fear/delayed-hit transactions. */
public final class EntityTasmanianDevil extends EntityAnimal implements IAnimatedEntity, TargetsDroppedItems {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /**
     * Alex's Mobs' {@code registerGoals}, line for line on Behavioral; its prey and foods come from
     * {@link TasmanianRegistry}, as before. It goes for food only while it can forage, so it doesn't leave a fight or a
     * mate for a bone, and it holds still while it sits or basks, as its original's {@code travel} has it.
     */
    public static final Behavior<EntityTasmanianDevil> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityTasmanianDevil>targetSelector()
                .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, true, EntityTasmanianDevil.class))
                .add(
                    2,
                    "prey",
                    p -> new TargetGoals.NearestAttackable<>(
                        p,
                        NAV,
                        EntityLivingBase.class,
                        120,
                        false,
                        false,
                        TasmanianRegistry::prey))
                .add(
                    3,
                    "targetItems",
                    p -> ModernGoals
                        .onlyWhen(EntityTasmanianDevil::canForage, new CreatureAITargetItems<>(p, NAV, false, 30)))
                .build(),
            ModernGoals.<EntityTasmanianDevil>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                .add(1, "melee", p -> new MeleeAttackGoal<>(p, NAV, 1.5D, true))
                .add(
                    2,
                    "tempt",
                    p -> new TemptGoal<EntityTasmanianDevil>(p, NAV, 1.1D, TasmanianRegistry::howl, false) {

                        @Override
                        public void tick() {
                            super.tick();
                            if (mob.getAnimation() == NO_ANIMATION) mob.wake();
                        }
                    })
                .add(3, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1.0D, 60))
                .add(4, "breed", p -> new BreedGoal<EntityTasmanianDevil>(p, NAV, 1.0D) {

                    @Override
                    protected void breed() {
                        mob.breedWith((EntityTasmanianDevil) partner);
                    }
                })
                .add(5, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .add(6, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls(mob -> !mob.shouldMove())))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_HOWL = Animation.create(40), ANIMATION_ATTACK = Animation.create(8);
    public float prevBaskProgress, baskProgress, prevSitProgress, sitProgress;
    private Animation animation = NO_ANIMATION;
    private int animationTick, sittingTime, maxSitTime, scareTime, forcedAge, growthParticles;
    private boolean noAI, acting, breedingCommit, delivering;
    private int pendingBonemeal;
    private ItemStack pendingRemainder;
    private EntityLivingBase animationVictim;

    public EntityTasmanianDevil(World world) {
        super(world);
        setSize(.7F, .8F);
        setScale(1);
        stepHeight = 1;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(14);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public boolean isNoAI() {
        return noAI;
    }

    public boolean isSitting() {
        return (dataWatcher.getWatchableObjectByte(20) & 1) != 0;
    }

    public boolean isBasking() {
        return (dataWatcher.getWatchableObjectByte(20) & 2) != 0;
    }

    public boolean shouldMove() {
        return !noAI && !isSitting() && !isBasking();
    }

    public int getScareTime() {
        return scareTime;
    }

    public int getPendingBonemeal() {
        return pendingBonemeal;
    }

    public boolean hasPendingFood() {
        return pendingBonemeal > 0 || pendingRemainder != null;
    }

    public boolean canForage() {
        return !noAI && !acting
            && !delivering
            && !isInLove()
            && getAttackTarget() == null
            && animation == NO_ANIMATION
            && ridingEntity == null
            && riddenByEntity == null
            && getHeldItem() == null
            && !hasPendingFood();
    }

    public void setSitting(boolean value) {
        dataWatcher.updateObject(20, value ? (byte) 1 : (byte) (dataWatcher.getWatchableObjectByte(20) & ~1));
    }

    public void setBasking(boolean value) {
        dataWatcher.updateObject(20, value ? (byte) 2 : (byte) (dataWatcher.getWatchableObjectByte(20) & ~2));
    }

    public void wake() {
        setSitting(false);
        setBasking(false);
        sittingTime = 0;
    }

    public void setNoAI(boolean value) {
        noAI = value;
        // The brain rests while NoAI holds.
        Hosts.setNoAI(this, value);
        if (value) {
            setAttackTarget(null);
            setRevengeTarget(null);
            setAnimation(NO_ANIMATION);
            scareTime = 0;
        }
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityTasmanianDevil(worldObj);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return TasmanianRegistry.breeding(stack);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return TasmanianRegistry.spawnBase(worldObj, x, y - 1, z) && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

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
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int tick) {
        animationTick = tick;
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public Animation[] getAnimations() {
        return new Animation[] { ANIMATION_ATTACK, ANIMATION_HOWL };
    }

    @Override
    public void setAnimation(Animation value) {
        if (animation == value) return;
        animation = value == null ? NO_ANIMATION : value;
        animationTick = 0;
        animationVictim = null;
        if (animation == ANIMATION_HOWL) {
            setSitting(true);
            sittingTime = 0;
            maxSitTime = Math.max(40, maxSitTime);
        }
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:tasmanian_devil_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:tasmanian_devil_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {}

    public int loveTime() {
        return ((industries.angelic.mobrewind.mixins.early.minecraft.AccessorAnimalLove) (Object) this)
            .mobrewind$getLoveTime();
    }

    private void restoreLove(int ticks) {
        ((industries.angelic.mobrewind.mixins.early.minecraft.AccessorAnimalLove) (Object) this)
            .mobrewind$setLoveTime(ticks);
    }

    public boolean readyToBreed() {
        return !worldObj.isRemote && !noAI
            && !acting
            && !breedingCommit
            && isEntityAlive()
            && getGrowingAge() == 0
            && isInLove()
            && getAttackTarget() == null
            && animation != ANIMATION_HOWL;
    }

    public boolean breedWith(EntityTasmanianDevil mate) {
        if (mate == null || mate == this
            || mate.worldObj != worldObj
            || !readyToBreed()
            || !mate.readyToBreed()
            || getDistanceSqToEntity(mate) >= 9
            || !canEntityBeSeen(mate)) return false;
        breedingCommit = mate.breedingCommit = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new TasmanianActionEvent(Kind.BREED, this, mate, null))
                || !breedingValid(mate)) return false;
            EntityTasmanianDevil child = new EntityTasmanianDevil(worldObj);
            child.setGrowingAge(-24000);
            child.setPosition(posX, posY, posZ);
            if (!worldObj.getCollidingBoundingBoxes(child, child.boundingBox)
                .isEmpty()) return false;
            int loveA = loveTime(), loveB = mate.loveTime();
            EntityPlayer breeder = func_146083_cb() != null ? func_146083_cb() : mate.func_146083_cb();
            setGrowingAge(6000);
            mate.setGrowingAge(6000);
            resetInLove();
            mate.resetInLove();
            if (!worldObj.spawnEntityInWorld(child)) {
                child.setDead();
                if (isEntityAlive() && getGrowingAge() == 6000 && !isInLove()) {
                    setGrowingAge(0);
                    restoreLove(loveA);
                }
                if (mate.isEntityAlive() && mate.getGrowingAge() == 6000 && !mate.isInLove()) {
                    mate.setGrowingAge(0);
                    mate.restoreLove(loveB);
                }
                return false;
            }
            worldObj.setEntityState(this, (byte) 18);
            if (breeder != null) breeder.triggerAchievement(net.minecraft.stats.StatList.field_151186_x);
            if (worldObj.getGameRules()
                .getGameRuleBooleanValue("doMobLoot"))
                worldObj.spawnEntityInWorld(
                    new net.minecraft.entity.item.EntityXPOrb(worldObj, posX, posY, posZ, rand.nextInt(7) + 1));
            trace("BIRTH");
            return true;
        } finally {
            breedingCommit = mate.breedingCommit = false;
        }
    }

    private boolean breedingValid(EntityTasmanianDevil mate) {
        return isEntityAlive() && mate.isEntityAlive()
            && !noAI
            && !mate.noAI
            && mate.worldObj == worldObj
            && getGrowingAge() == 0
            && mate.getGrowingAge() == 0
            && isInLove()
            && mate.isInLove()
            && getAttackTarget() == null
            && mate.getAttackTarget() == null
            && animation != ANIMATION_HOWL
            && mate.animation != ANIMATION_HOWL
            && getDistanceSqToEntity(mate) < 9
            && canEntityBeSeen(mate);
    }

    public boolean canReachVictim(EntityLivingBase v) {
        return v != null && v != this
            && v.worldObj == worldObj
            && v.isEntityAlive()
            && !isOnSameTeam(v)
            && !(v instanceof EntityTasmanianDevil)
            && !(v instanceof EntityPlayer && ((EntityPlayer) v).capabilities.disableDamage)
            && getDistanceSq(v.posX, v.boundingBox.minY, v.posZ) <= width * 2F * width * 2F + v.width
            && canEntityBeSeen(v);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (worldObj.isRemote || noAI
            || acting
            || animation != NO_ANIMATION
            || !(target instanceof EntityLivingBase)
            || !canReachVictim((EntityLivingBase) target)) return false;
        setAnimation(ANIMATION_ATTACK);
        animationVictim = (EntityLivingBase) target;
        wake();
        return true;
    }

    private void strike() {
        EntityLivingBase v = animationVictim;
        if (acting || noAI || v != getAttackTarget() || !canReachVictim(v)) return;
        acting = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new TasmanianActionEvent(Kind.HIT, this, v, null)) || !isEntityAlive()
                || noAI
                || v != animationVictim
                || v != getAttackTarget()
                || !canReachVictim(v)) return;
            RejectedMobHitState state = new RejectedMobHitState(v);
            int victimLove = v instanceof EntityAnimal
                ? ((industries.angelic.mobrewind.mixins.early.minecraft.AccessorAnimalLove) (Object) v)
                    .mobrewind$getLoveTime()
                : 0;
            float health = v.getHealth() + v.getAbsorptionAmount();
            boolean accepted = v.attackEntityFrom(
                DamageSource.causeMobDamage(this),
                (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue())
                && v.getHealth() + v.getAbsorptionAmount() < health;
            if (!accepted) {
                state.restore();
                if (victimLove > 0 && !((EntityAnimal) v).isInLove())
                    ((industries.angelic.mobrewind.mixins.early.minecraft.AccessorAnimalLove) (Object) v)
                        .mobrewind$setLoveTime(victimLove);
            } else
                if (isEntityAlive() && !noAI && v == getAttackTarget() && v == animationVictim && canReachVictim(v)) {
                    double yaw = Math.toRadians(rotationYaw);
                    motionX -= Math.sin(yaw) * .02F;
                    motionZ += Math.cos(yaw) * .02F;
                    ModernKnockback.apply(v, v.posX - posX, v.posZ - posZ, 1);
                    trace("HIT");
                }
        } finally {
            acting = false;
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        RejectedMobHitState state = new RejectedMobHitState(this);
        int love = loveTime();
        float health = getHealth() + getAbsorptionAmount();
        boolean accepted = super.attackEntityFrom(source, amount) && getHealth() + getAbsorptionAmount() < health;
        if (!accepted) {
            state.restore();
            if (!isInLove()) restoreLove(love);
        } else wake();
        return accepted;
    }

    private static ItemStack remainder(ItemStack stack) {
        ItemStack single = stack.copy();
        single.stackSize = 1;
        return single.getItem()
            .hasContainerItem(single)
                ? single.getItem()
                    .getContainerItem(single)
                : null;
    }

    private boolean validHeld(EntityPlayer player, int slot, ItemStack stack, ItemStack before) {
        return isEntityAlive() && !noAI
            && player.isEntityAlive()
            && player.worldObj == worldObj
            && player.inventory.currentItem == slot
            && player.inventory.getStackInSlot(slot) == stack
            && ItemStack.areItemStacksEqual(stack, before)
            && getDistanceSqToEntity(player) < 64;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack stack = player.getHeldItem();
        boolean howling = TasmanianRegistry.howl(stack) && animation != ANIMATION_HOWL;
        boolean feeding = TasmanianRegistry.breeding(stack) && (isChild() || getGrowingAge() == 0 && !isInLove());
        if (!howling && !feeding) return super.interact(player);
        if (noAI || acting || delivering || hasPendingFood()) return false;
        if (worldObj.isRemote) return true;
        int slot = player.inventory.currentItem, age = getGrowingAge(), love = loveTime();
        ItemStack before = stack.copy();
        boolean creative = player.capabilities.isCreativeMode;
        acting = true;
        try {
            if (MinecraftForge.EVENT_BUS
                .post(new TasmanianActionEvent(howling ? Kind.HOWL : Kind.FEED, this, player, before))
                || !validHeld(player, slot, stack, before)
                || getGrowingAge() != age
                || loveTime() != love
                || creative != player.capabilities.isCreativeMode
                || howling && animation == ANIMATION_HOWL) return false;
            ItemStack container = creative ? null : remainder(before);
            if (!validHeld(player, slot, stack, before) || creative != player.capabilities.isCreativeMode
                || getGrowingAge() != age
                || loveTime() != love
                || howling && animation == ANIMATION_HOWL) return false;
            if (!creative) {
                ItemStack left = stack.copy();
                left.stackSize--;
                player.inventory.setInventorySlotContents(slot, left.stackSize > 0 ? left : null);
                player.inventory.markDirty();
                pendingRemainder = container == null || container.stackSize < 1 ? null : container.copy();
            }
            if (howling) {
                setAnimation(ANIMATION_HOWL);
                playSound("random.eat", 1, 1);
                trace("HOWL_PAID");
            } else if (age < 0) {
                int gain = (int) ((-age / 20) * .1F) * 20;
                setGrowingAge(Math.min(0, age + gain));
                forcedAge += getGrowingAge() - age;
                if (getGrowingAge() == 0) setGrowingAge(forcedAge);
                worldObj.setEntityState(this, (byte) 70);
            } else {
                func_146082_f(player);
                wake();
            }
            return true;
        } finally {
            acting = false;
        }
    }

    private boolean validDropped(EntityItem item, ItemStack stack, ItemStack before) {
        return isEntityAlive() && !noAI
            && item.isEntityAlive()
            && item.worldObj == worldObj
            && item.ticksExisted > 30
            && item.getEntityItem() == stack
            && ItemStack.areItemStacksEqual(stack, before)
            && TasmanianRegistry.dropped(stack)
            && getDistanceSqToEntity(item) < 2
            && canEntityBeSeen(item)
            && !isInLove()
            && getAttackTarget() == null
            && animation == NO_ANIMATION
            && ridingEntity == null
            && riddenByEntity == null
            && getHeldItem() == null
            && !hasPendingFood();
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return TasmanianRegistry.dropped(stack);
    }

    /** The food can still be refused by its event; the goal then leaves it where it lies. */
    @Override
    public boolean mayTakeItem(EntityItem item) {
        if (worldObj.isRemote || !canForage() || item == null || item.getEntityItem() == null) return false;
        ItemStack stack = item.getEntityItem(), before = stack.copy();
        if (!validDropped(item, stack, before)) return false;
        acting = true;
        try {
            boolean bone = stack.getItem() == Items.bone;
            return !MinecraftForge.EVENT_BUS
                .post(new TasmanianActionEvent(bone ? Kind.BONE_MEAL : Kind.FEED, this, item, before))
                && validDropped(item, stack, before);
        } finally {
            acting = false;
        }
    }

    /** Eats one of the item, which the goal then takes from the stack on the ground. */
    @Override
    public void onGetItem(EntityItem item) {
        ItemStack stack = item.getEntityItem();
        boolean bone = stack.getItem() == Items.bone;
        ItemStack container = remainder(stack);
        pendingRemainder = container == null || container.stackSize < 1 ? null : container.copy();
        if (bone) pendingBonemeal = 3;
        else heal(5);
        playSound(bone ? "mob.skeleton.step" : "random.eat", 1, 1);
        wake();
        trace(bone ? "BONE_PAID" : "MEAT_PAID");
    }

    /** Takes one of a dropped food at once, as the goal does once it reaches it. */
    public boolean acceptDroppedFood(EntityItem item) {
        if (!mayTakeItem(item)) return false;
        onGetItem(item);
        ItemStack left = item.getEntityItem()
            .copy();
        left.stackSize--;
        if (left.stackSize <= 0) item.setDead();
        else item.setEntityItemStack(left);
        return true;
    }

    /** Keep paid outputs until the real EntityJoinWorld delivery succeeds, including reloads/reentrant hooks. */
    private void deliverFood() {
        if (worldObj.isRemote || delivering || acting || !isEntityAlive()) return;
        delivering = true;
        try {
            for (int i = 0; i < 3 && pendingBonemeal > 0; i++) {
                int before = pendingBonemeal;
                EntityItem out = new EntityItem(worldObj, posX, posY, posZ, new ItemStack(Items.dye, 1, 15));
                out.delayBeforeCanPickup = 10;
                if (!worldObj.spawnEntityInWorld(out)) {
                    out.setDead();
                    break;
                }
                if (pendingBonemeal == before) pendingBonemeal--;
            }
            if (pendingRemainder != null) {
                ItemStack before = pendingRemainder;
                EntityItem out = new EntityItem(worldObj, posX, posY, posZ, before.copy());
                out.delayBeforeCanPickup = 10;
                if (worldObj.spawnEntityInWorld(out)) {
                    if (pendingRemainder == before) pendingRemainder = null;
                } else out.setDead();
            }
        } finally {
            delivering = false;
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevSitProgress = sitProgress;
        prevBaskProgress = baskProgress;
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() ? 1 : -1), 0, 5);
        baskProgress = MathHelper.clamp_float(baskProgress + (isBasking() ? 1 : -1), 0, 5);
        if (!worldObj.isRemote) {
            deliverFood();
            if (!noAI) {
                if (animation == ANIMATION_ATTACK && animationTick == 5) strike();
                // Alex's Mobs lets it sit and bask afloat, stuck where it is; it gets up in water instead.
                if ((isSitting() || isBasking())
                    && (++sittingTime > maxSitTime || isInWater() && animation != ANIMATION_HOWL)) {
                    wake();
                    maxSitTime = 75 + rand.nextInt(50);
                }
                if (motionX * motionX + motionY * motionY + motionZ * motionZ < .03 && animation == NO_ANIMATION
                    && !isInWater()
                    && !isSitting()
                    && !isBasking()
                    && !isInLove()
                    && getAttackTarget() == null
                    && moveForward == 0
                    && rand.nextInt(100) == 0) {
                    sittingTime = 0;
                    maxSitTime = 100 + rand.nextInt(550);
                    if (rand.nextBoolean()) setSitting(true);
                    else setBasking(true);
                }
                if (animation == ANIMATION_HOWL && animationTick == 1)
                    playSound("mobrewind:tasmanian_devil_roar", 2, getSoundPitch());
                if (animation == ANIMATION_HOWL && animationTick > 3) scareTime = 40;
                if (scareTime > 0) {
                    frighten();
                    scareTime--;
                }
                EntityLivingBase target = getAttackTarget();
                if (target != null && target.isEntityAlive()
                    && (getAITarget() == null || !getAITarget().isEntityAlive())) setRevengeTarget(target);
                if (animation != ANIMATION_HOWL && (isSitting() || isBasking()) && (target != null || isInLove()))
                    wake();
            }
            if (ticksExisted % 20 == 0 && ticksExisted < 3000) trace("TICK");
        } else if (growthParticles > 0) {
            if (growthParticles-- % 4 == 0) worldObj.spawnParticle(
                "happyVillager",
                posX + (rand.nextDouble() - .5) * width,
                posY + rand.nextDouble() * height,
                posZ + (rand.nextDouble() - .5) * width,
                0,
                0,
                0);
        }
        // Source Tasmanian combat/howl checks precede this handler (unlike Dropbear's tick order).
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    private void frighten() {
        if (acting) return;
        acting = true;
        try {
            for (Object o : worldObj.getEntitiesWithinAABB(EntityMob.class, boundingBox.expand(16, 8, 16))) {
                EntityMob mob = (EntityMob) o;
                if (MinecraftForge.EVENT_BUS.post(new TasmanianActionEvent(Kind.FEAR, this, mob, null))
                    || !isEntityAlive()
                    || noAI
                    || !mob.isEntityAlive()
                    || mob.worldObj != worldObj
                    || !boundingBox.expand(16, 8, 16)
                        .intersectsWith(mob.boundingBox))
                    continue;
                mob.setAttackTarget(null);
                mob.setTarget(null);
                mob.setRevengeTarget(null);
                // Source refreshes timer40 every howl frame, accidentally repathing every tick. Use world-tick cadence.
                if (ticksExisted % 5 == 0) {
                    Vec3 away = net.minecraft.entity.ai.RandomPositionGenerator
                        .findRandomTargetBlockAwayFrom(mob, 20, 7, Vec3.createVectorHelper(posX, posY, posZ));
                    if (away != null) mob.getNavigator()
                        .tryMoveToXYZ(away.xCoord, away.yCoord, away.zCoord, 1.5);
                }
            }
        } finally {
            acting = false;
        }
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == 70) growthParticles = 40;
        else super.handleHealthUpdate(state);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Sitting", isSitting());
        n.setBoolean("Basking", isBasking());
        n.setBoolean("NoAI", noAI);
        n.setInteger("RestTime", sittingTime);
        n.setInteger("MaxRestTime", maxSitTime);
        n.setInteger("ScareTime", scareTime);
        n.setInteger("HowlTick", animation == ANIMATION_HOWL ? animationTick : -1);
        n.setInteger("ForcedAge", forcedAge);
        n.setInteger("PendingBonemeal", pendingBonemeal);
        if (pendingRemainder != null)
            n.setTag("PendingFoodContainer", pendingRemainder.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setSitting(n.getBoolean("Sitting"));
        setBasking(n.getBoolean("Basking"));
        int howl = n.hasKey("HowlTick") ? n.getInteger("HowlTick") : -1;
        setAnimation(howl >= 0 && howl < 40 ? ANIMATION_HOWL : NO_ANIMATION);
        if (animation == ANIMATION_HOWL) animationTick = howl;
        maxSitTime = MathHelper.clamp_int(n.getInteger("MaxRestTime"), 0, 649);
        sittingTime = MathHelper.clamp_int(n.getInteger("RestTime"), 0, maxSitTime);
        scareTime = MathHelper.clamp_int(n.getInteger("ScareTime"), 0, 40);
        forcedAge = MathHelper.clamp_int(n.getInteger("ForcedAge"), 0, 24000);
        pendingBonemeal = MathHelper.clamp_int(n.getInteger("PendingBonemeal"), 0, 3);
        pendingRemainder = n.hasKey("PendingFoodContainer")
            ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("PendingFoodContainer"))
            : null;
        if (pendingRemainder != null && pendingRemainder.stackSize <= 0) pendingRemainder = null;
        setNoAI(n.getBoolean("NoAI"));
        animationVictim = null;
        setAttackTarget(null);
        setRevengeTarget(null);
    }

    private void trace(String event) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("TasmanianTrace"))
            MobRewind.LOG.info(
                "[TasmanianTrace] {} id={} tick={} pos={},{},{} yaw={} body={} motion={},{},{} hp={} sit={} bask={} clip={} fear={} pending={}",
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
                isBasking(),
                animationTick,
                scareTime,
                pendingBonemeal);
    }
}
