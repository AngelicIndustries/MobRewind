/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAISwimBottom;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.TryFindWaterGoal;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' triops: a little shield-backed crustacean of desert pools that grubs along the bottom. Fed a carrot it
 * seeks a mate; the pair meet and one lays a clutch of eggs on the surface, which hatch into babies. It eats
 * mosquito larvae too. A water bucket scoops it up.
 */
public final class EntityTriops extends EntityWaterMob implements TargetsDroppedItems, Bucketable, ModernGait {

    /** Alex's Mobs' water-bound navigator. */
    private static final NavProfile NAV = NavProfile.of(Free.swimmer());

    /** Alex's Mobs' triops goals, with the partner's side of breeding a goal of its own. */
    public static final Behavior<EntityTriops> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityTriops>goalSelector()
                    .add(0, "breed", BreedGoal::new)
                    .add(0, "meetMate", MeetMateGoal::new)
                    .add(1, "layEggs", LayEggGoal::new)
                    .add(2, "tryFindWater", p -> new TryFindWaterGoal<>(p, NAV))
                    // Alex's Mobs' item target goal, among the goals here so it doesn't steer beside them.
                    .add(2, "items", p -> new CreatureAITargetItems<>(p, NAV, false, 10))
                    .add(3, "panic", p -> new PanicGoal<>(p, NAV, 1.0D))
                    .add(4, "swimBottom", p -> new AnimalAISwimBottom<>(p, NAV, 1.0D, 7))
                    .build(),
                ModernGoals.controls()))
        // AquaticMoveController(this, 1, 15).
        .motor(AquaticMotor.of(1.0F, 15.0F))
        .build();

    private static final int FROM_BUCKET = 20, SCALE = 21, BABY_AGE = 22, PITCH = 23;

    public float prevOnLandProgress, onLandProgress, prevSwimRot, swimRot, tail1Yaw, prevTail1Yaw, tail2Yaw,
        prevTail2Yaw, prevTriopsPitch;
    boolean fedCarrot, pregnant;
    int breedCooldown;
    EntityTriops breedWith;

    public EntityTriops(World world) {
        super(world);
        setSize(.7F, .25F);
        tail1Yaw = prevTail1Yaw = tail2Yaw = prevTail2Yaw = rotationYaw;
    }

    /** Alex's Mobs' {@code triops_breedables}: carrots. */
    private static boolean carrot(ItemStack stack) {
        if (stack == null) return false;
        if (stack.getItem() == Items.carrot) return true;
        for (int id : OreDictionary.getOreIDs(stack))
            if ("cropCarrot".equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FROM_BUCKET, (byte) 0);
        dataWatcher.addObject(SCALE, 1F);
        dataWatcher.addObject(BABY_AGE, 0);
        dataWatcher.addObject(PITCH, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public boolean isFromBucket() {
        return dataWatcher.getWatchableObjectByte(FROM_BUCKET) != 0;
    }

    private void setFromBucket(boolean fromBucket) {
        dataWatcher.updateObject(FROM_BUCKET, (byte) (fromBucket ? 1 : 0));
    }

    public float getTriopsScale() {
        return dataWatcher.getWatchableObjectFloat(SCALE);
    }

    private void setTriopsScale(float scale) {
        dataWatcher
            .updateObject(SCALE, Float.isFinite(scale) && scale > 0 ? MathHelper.clamp_float(scale, .25F, 4) : 1);
    }

    public int getBabyAge() {
        return dataWatcher.getWatchableObjectInt(BABY_AGE);
    }

    private void setBabyAge(int age) {
        dataWatcher.updateObject(BABY_AGE, age);
    }

    @Override
    public boolean isChild() {
        return getBabyAge() < 0;
    }

    /** Fresh from its egg: ten minutes from grown. */
    public void makeBaby() {
        setBabyAge(-12000);
    }

    /** Its body's pitch with its swim. */
    public float getTriopsPitch() {
        return dataWatcher.getWatchableObjectFloat(PITCH);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setTriopsScale(.9F + rand.nextFloat() * .2F);
        return super.onSpawnWithEgg(data);
    }

    @Override
    protected boolean canDespawn() {
        return !isChild() && !isFromBucket() && !fedCarrot && !hasCustomNameTag();
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.triops.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.TRIOPS_SPAWN_EGG);
    }

    /** In water two blocks deep. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.triopsSpawnRolls <= 1 || rand.nextInt(MobConfig.triopsSpawnRolls) == 0)
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water
            && worldObj.getBlock(x, y + 1, z)
                .getMaterial() == Material.water
            && worldObj.checkNoEntityCollision(boundingBox);
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return (carrot(stack) || stack.getItem() == ModItems.MOSQUITO_LARVA) && !fedCarrot;
    }

    /** It eats what it takes; a carrot sets it seeking a mate. */
    @Override
    public void onGetItem(EntityItem item) {
        if (!(item.getEntityItem()
            .getItem() instanceof ItemFood)) return;
        playSound("random.eat", getSoundVolume(), getSoundPitch());
        heal(5);
        if (!worldObj.isRemote && breedCooldown == 0 && !fedCarrot) {
            fedCarrot = true;
            worldObj.setEntityState(this, (byte) 67);
        }
    }

    /** Given a carrot or a mosquito larva, it eats it; else a water bucket scoops it up. */
    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held != null && canTargetItem(held)) {
            if (!worldObj.isRemote) {
                if (!player.capabilities.isCreativeMode && --held.stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
                heal(5);
                if (carrot(held)) {
                    if (breedCooldown == 0) worldObj.setEntityState(this, (byte) 67);
                    fedCarrot = true;
                }
            }
            return true;
        }
        return Bucketable.pickUp(this, player) || super.interact(player);
    }

    boolean isSearchingForMate() {
        return isEntityAlive() && isInWater() && fedCarrot && breedCooldown <= 0;
    }

    @Override
    public void handleHealthUpdate(byte id) {
        if (id == 67) for (int i = 0; i < 5; i++) worldObj.spawnParticle(
            "happyVillager",
            posX + (rand.nextDouble() - .5) * width,
            posY + height * .8,
            posZ + (rand.nextDouble() - .5) * width,
            0,
            0,
            0);
        else if (id == 68) worldObj.spawnParticle("heart", posX, posY + height * .8, posZ, 0, 0, 0);
        else super.handleHealthUpdate(id);
    }

    @Override
    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.TRIOPS_BUCKET);
        NBTTagCompound data = new NBTTagCompound(), tag = new NBTTagCompound();
        writeEntityToNBT(data);
        tag.setTag("TriopsTag", data);
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    @Override
    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound() && bucket.getTagCompound()
            .hasKey("TriopsTag"))
            readEntityFromNBT(
                bucket.getTagCompound()
                    .getCompoundTag("TriopsTag"));
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setFromBucket(true);
        setAir(300);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevOnLandProgress = onLandProgress;
        prevSwimRot = swimRot;
        prevTail1Yaw = tail1Yaw;
        prevTail2Yaw = tail2Yaw;
        prevTriopsPitch = getTriopsPitch();
        boolean onLand = !isInWater() && onGround;
        onLandProgress = MathHelper.clamp_float(onLandProgress + (onLand ? 1 : -1), 0, 5);
        tail1Yaw = approachDegrees(tail1Yaw, renderYawOffset, 7);
        tail2Yaw = approachDegrees(tail2Yaw, tail1Yaw, 7);
        if (onLandProgress == 0)
            swimRot = approachDegrees(swimRot, (float) (20 * Math.sin(limbSwing) * limbSwingAmount), 2);
        if (worldObj.isRemote) return;
        Entities.syncAngle(this, PITCH, (float) -Math.toDegrees(motionY * 2.2));
        if (breedCooldown > 0) breedCooldown--;
        // Alex's Mobs never ages a hatchling; here it grows up in the ten minutes it was given.
        if (getBabyAge() < 0) setBabyAge(getBabyAge() + 1);
    }

    private static float approachDegrees(float from, float to, float step) {
        return from + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to - from), -step, step);
    }

    /** In water it swims with drag, sinking a little. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
        if (!isInWater()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveFlying(strafe, forward, getAIMoveSpeed());
        moveEntity(motionX, motionY, motionZ);
        motionX *= .9;
        motionY *= .8;
        motionZ *= .9;
        if (getAttackTarget() == null) motionY -= .005;
        MobLocomotion.updateSwimGait(this);
    }

    /** Its gait follows how far it swam, up and down too. */
    @Override
    public float gaitTarget(double dx, double dy, double dz) {
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * 6;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("FromBucket", isFromBucket());
        tag.setBoolean("FedCarrot", fedCarrot);
        tag.setBoolean("Pregnant", pregnant);
        tag.setInteger("BreedCooldown", breedCooldown);
        tag.setFloat("TriopsScale", getTriopsScale());
        tag.setInteger("BabyAge", getBabyAge());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFromBucket(tag.getBoolean("FromBucket"));
        fedCarrot = tag.getBoolean("FedCarrot");
        pregnant = tag.getBoolean("Pregnant");
        breedCooldown = tag.getInteger("BreedCooldown");
        setTriopsScale(tag.hasKey("TriopsScale") ? tag.getFloat("TriopsScale") : 1);
        setBabyAge(tag.getInteger("BabyAge"));
    }

    /**
     * Alex's Mobs' triops {@code BreedGoal}: fed, it looks every few seconds for the nearest other triops seeking a
     * mate within ten blocks, swims to it, and once they touch it is carrying eggs.
     */
    private static final class BreedGoal extends ModernGoal<EntityTriops> {

        private EntityTriops partner;
        private int executionCooldown = 50;

        BreedGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isInWater() || !mob.fedCarrot || mob.breedCooldown > 0 || mob.breedWith != null) return false;
            if (executionCooldown > 0) {
                executionCooldown--;
                return false;
            }
            executionCooldown = 50 + random().nextInt(50);
            partner = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityTriops.class, mob.boundingBox.expand(10, 8, 10))) {
                EntityTriops other = (EntityTriops) o;
                if (other != mob && other.isSearchingForMate() && mob.getDistanceSqToEntity(other) < best) {
                    best = mob.getDistanceSqToEntity(other);
                    partner = other;
                }
            }
            if (partner == null) return false;
            partner.breedWith = mob;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return partner != null && !mob.pregnant
                && !partner.pregnant
                && mob.breedWith == null
                && partner.isSearchingForMate()
                && mob.isSearchingForMate();
        }

        @Override
        public void stop() {
            mob.fedCarrot = false;
            mob.breedCooldown = 1200 + random().nextInt(3600);
            partner = null;
        }

        @Override
        public void tick() {
            navigation().moveTo(partner, 1.0D);
            if (mob.getDistanceToEntity(partner) < 1.2F) {
                mob.worldObj.setEntityState(mob, (byte) 68);
                mob.pregnant = true;
            }
        }
    }

    /**
     * The other side of Alex's Mobs' {@code BreedGoal}, which moves its partner itself: chosen as a mate, it swims to
     * the one that chose it; once they have bred it rests as long, where Alex's Mobs' partner never seeks a mate again.
     */
    private static final class MeetMateGoal extends ModernGoal<EntityTriops> {

        MeetMateGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.breedWith != null;
        }

        @Override
        public boolean canContinueToUse() {
            EntityTriops mate = mob.breedWith;
            return mate != null && mate.isSearchingForMate() && mob.isSearchingForMate();
        }

        @Override
        public void stop() {
            EntityTriops mate = mob.breedWith;
            if (mate != null && mate.pregnant) {
                mob.fedCarrot = false;
                mob.breedCooldown = 1200 + random().nextInt(3600);
            }
            mob.breedWith = null;
        }

        @Override
        public void tick() {
            navigation().moveTo(mob.breedWith, 1.0D);
        }
    }

    /** Alex's Mobs' triops {@code LayEggGoal}: carrying eggs, it lays them on open water within five blocks. */
    private static final class LayEggGoal extends ModernGoal<EntityTriops> {

        private int[] egg;

        LayEggGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.pregnant || random().nextInt(30) != 0) return false;
            egg = findSpot();
            return egg != null;
        }

        private int[] findSpot() {
            int bx = MathHelper.floor_double(mob.posX), by = MathHelper.floor_double(mob.posY),
                bz = MathHelper.floor_double(mob.posZ);
            for (int i = 0; i < 10; i++) {
                int x = bx + random().nextInt(10) - 5, y = by + 10, z = bz + random().nextInt(10) - 5;
                while (y > 0 && mob.worldObj.isAirBlock(x, y - 1, z)) y--;
                if (mob.worldObj.isAirBlock(x, y, z) && mob.worldObj.getBlock(x, y - 1, z)
                    .getMaterial() == Material.water) return new int[] { x, y, z };
            }
            return null;
        }

        @Override
        public boolean canContinueToUse() {
            return egg != null && mob.pregnant && mob.worldObj.isAirBlock(egg[0], egg[1], egg[2]);
        }

        @Override
        public void stop() {
            egg = null;
        }

        @Override
        public void tick() {
            navigation().moveTo(egg[0], egg[1], egg[2], 1.0D);
            if (mob.getDistanceSq(egg[0] + .5, egg[1], egg[2] + .5) < 2) {
                mob.pregnant = false;
                mob.worldObj.setBlock(egg[0], egg[1], egg[2], ModBlocks.TRIOPS_EGGS);
            }
        }
    }
}
