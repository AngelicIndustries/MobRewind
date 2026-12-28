/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' banana slug: a slow slug in four colours that climbs walls, leaves a fading slime trail, and drops a
 * glob of slime every 20 to 30 minutes. It breeds on brown mushrooms.
 */
public final class EntityBananaSlug extends EntityAnimal implements ModernGait {

    /** It walks, and paths up walls it climbs, as a spider does. */
    private static final NavProfile NAV = NavProfile.of(
        Ground.walker()
            .climbing(false, true));

    /** Alex's Mobs' banana slug goals. */
    public static final Behavior<EntityBananaSlug> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityBananaSlug>goalSelector()
                    .add(1, "float", p -> new FloatGoal<>(p, NAV))
                    .add(2, "tempt", p -> new TemptGoal<>(p, NAV, 1, EntityBananaSlug::food, false))
                    .add(3, "breed", p -> new BreedGoal<>(p, NAV, 1))
                    .add(4, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 40, 1, 10, 7))
                    .add(5, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 5.0F))
                    .add(6, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
        // Alex's Mobs' head: at most 4 degrees off its body, pitching a degree a tick.
        .walk(WalkProfile.NATURAL.withHead(10, 1, 4))
        .build();

    private static final int VARIANT = 20, FACE = 21;
    private static final ForgeDirection[] SIDES = { ForgeDirection.NORTH, ForgeDirection.EAST, ForgeDirection.SOUTH,
        ForgeDirection.WEST };

    public float trailYaw, prevTrailYaw, trailVisibility, prevTrailVisibility, attachChangeProgress = 5,
        prevAttachChangeProgress = 5;
    public ForgeDirection prevAttachment = ForgeDirection.DOWN;
    private ForgeDirection observedAttachment = ForgeDirection.DOWN;
    private int timeUntilSlime;
    private double verticalTravel;
    private boolean descending;
    public float wallTurn, prevWallTurn;

    public EntityBananaSlug(World world) {
        super(world);
        setSize(.8F, .4F);
        timeUntilSlime = rand.nextInt(12000) + 24000;
        prevTrailYaw = trailYaw = renderYawOffset;
    }

    public static boolean food(ItemStack stack) {
        return stack != null && stack.getItem() == Item.getItemFromBlock(Blocks.brown_mushroom);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(VARIANT, 0);
        dataWatcher.addObject(FACE, (byte) ForgeDirection.DOWN.ordinal());
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.1);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT);
    }

    public void setVariant(int variant) {
        dataWatcher.updateObject(VARIANT, MathHelper.clamp_int(variant, 0, 3));
    }

    public ForgeDirection getAttachmentFacing() {
        return ForgeDirection.getOrientation(dataWatcher.getWatchableObjectByte(FACE));
    }

    private void setAttachmentFacing(ForgeDirection face) {
        dataWatcher.updateObject(FACE, (byte) face.ordinal());
    }

    @Override
    protected void jump() {
        // Walk into the riser and climb it. A normal jump clears a whole block mid-transition.
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            // Tracker interpolation already moved us. Include vertical travel in the crawl cycle.
            motionX = motionY = motionZ = 0;
            MobLocomotion.updateSwimGait(this);
        } else super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    public boolean isOnLadder() {
        return isCollidedHorizontally || getAttachmentFacing() != ForgeDirection.DOWN && !onGround;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return food(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityBananaSlug child = new EntityBananaSlug(worldObj);
        child.setVariant(getVariant());
        return child;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setVariant(rand.nextInt(4));
        return super.onSpawnWithEgg(data);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source != DamageSource.inWall && super.attackEntityFrom(source, amount);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {}

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.banana_slug.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        int count = rand.nextInt(3) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        if (count > 0) dropItem(ModItems.BANANA_SLUG_SLIME, count);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return (MobConfig.bananaSlugSpawnRolls <= 1 || rand.nextInt(MobConfig.bananaSlugSpawnRolls) == 0)
            && !worldObj.isAirBlock(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(boundingBox.minY) - 1,
                MathHelper.floor_double(posZ))
            && super.getCanSpawnHere();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevTrailYaw = trailYaw;
        trailYaw = trailYaw
            + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(renderYawOffset - trailYaw), -2, 2);
        prevTrailVisibility = trailVisibility;
        prevAttachChangeProgress = attachChangeProgress;
        ForgeDirection face = getAttachmentFacing();
        if (observedAttachment != face) {
            // Reverse an unfinished transition from its current angle.
            float start = face == prevAttachment ? 5 - attachChangeProgress : 0;
            prevAttachment = observedAttachment;
            observedAttachment = face;
            attachChangeProgress = prevAttachChangeProgress = start;
        }
        if (prevAttachment != face) {
            if (attachChangeProgress < 5) {
                attachChangeProgress++;
                trailYaw = renderYawOffset;
            } else prevAttachment = face;
        } else attachChangeProgress = 5;
        prevWallTurn = wallTurn;
        if (face.offsetY == 0) {
            // Ignore packet pauses and the small dip when cresting a block.
            double dy = posY - prevPosY;
            if (dy * verticalTravel < 0) verticalTravel = 0;
            verticalTravel += dy;
            if (Math.abs(verticalTravel) >= .18) descending = verticalTravel < 0;
            wallTurn = MathHelper.clamp_float(wallTurn + (descending ? .125F : -.125F), 0, 1);
        } else if (prevAttachment == face) {
            verticalTravel = 0;
            descending = false;
            prevWallTurn = wallTurn = 0;
        }
        double moved = Math.sqrt(
            (posX - prevPosX) * (posX - prevPosX) + (posY - prevPosY) * (posY - prevPosY)
                + (posZ - prevPosZ) * (posZ - prevPosZ));
        boolean showTrail = trailVisible() && moved > .03;
        if (showTrail) trailVisibility = Math.min(1, trailVisibility + .1F);
        else trailVisibility = Math.max(0, trailVisibility - (moved > .03 ? 1 : .1F));
        if (worldObj.isRemote) return;
        if (!onGround && !isInWater() && !handleLavaMovement()) {
            if (isCollidedVertically) setAttachmentFacing(ForgeDirection.UP);
            else {
                ForgeDirection closest = ForgeDirection.DOWN;
                double best = 100;
                int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY),
                    z = MathHelper.floor_double(posZ);
                for (ForgeDirection d : SIDES) {
                    int bx = x + d.offsetX, bz = z + d.offsetZ;
                    double dx = bx + .5 - posX, dy = y + .5 - posY, dz = bz + .5 - posZ,
                        distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (distance < best && worldObj.blockExists(bx, y, bz)
                        && worldObj.isSideSolid(bx, y, bz, d.getOpposite(), false)) {
                        best = distance;
                        closest = d;
                    }
                }
                setAttachmentFacing(closest);
            }
        } else setAttachmentFacing(ForgeDirection.DOWN);
        // Clinging to a wall it presses against it and slides down only slowly.
        face = getAttachmentFacing();
        if (face == ForgeDirection.UP) {
            // Keep ceiling contact instead of alternating between gravity and ladder lift.
            motionY = .04;
        } else if (face != ForgeDirection.DOWN) {
            if (!isCollidedHorizontally) {
                motionX += face.offsetX * .1;
                motionZ += face.offsetZ * .1;
            }
            if (!onGround && motionY < 0) motionY *= .5;
        }
        if (isEntityAlive() && !isChild() && --timeUntilSlime <= 0) {
            dropItem(ModItems.BANANA_SLUG_SLIME, 1);
            timeUntilSlime = rand.nextInt(12000) + 24000;
        }
    }

    /** Its legs follow how far it slid, climbing counted at half. */
    @Override
    public float gaitTarget(double dx, double dy, double dz) {
        return (float) Math.sqrt(dx * dx + dy * dy * .25 + dz * dz) * 16;
    }

    /** Its trail shows on a solid top under its tail, or on the wall it climbs; never in water. */
    private boolean trailVisible() {
        if (isInWater()) return false;
        ForgeDirection face = getAttachmentFacing();
        if (face == ForgeDirection.DOWN) {
            double back = isChild() ? -.35 : -.7, yaw = Math.toRadians(trailYaw);
            int x = MathHelper.floor_double(posX - Math.sin(yaw) * back),
                y = MathHelper.floor_double(boundingBox.minY - .1),
                z = MathHelper.floor_double(posZ + Math.cos(yaw) * back);
            AxisAlignedBB box = worldObj.getBlock(x, y, z)
                .getCollisionBoundingBoxFromPool(worldObj, x, y, z);
            return box != null && box.maxY - y >= .8;
        }
        if (face != ForgeDirection.DOWN && face != ForgeDirection.UP) {
            int x = MathHelper.floor_double(posX) + face.offsetX, z = MathHelper.floor_double(posZ) + face.offsetZ,
                y = MathHelper.floor_double(posY) + (descending ? 1 : -1);
            return worldObj.getBlock(x, y, z)
                .getCollisionBoundingBoxFromPool(worldObj, x, y, z) != null;
        }
        return face == ForgeDirection.UP;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Variant", getVariant());
        tag.setInteger("SlimeTime", timeUntilSlime);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setVariant(tag.getInteger("Variant"));
        if (tag.hasKey("SlimeTime")) timeUntilSlime = tag.getInteger("SlimeTime");
    }
}
