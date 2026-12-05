/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.core.nav.Cell;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.straddler.StraddlerEvent;
import industries.angelic.mobrewind.api.straddler.StraddlerRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Bucketable larva and live projectile. Flags20=from bucket,21=temporary,22=launched. */
public final class EntityStradpole extends EntityWaterMob {

    /** It swims through lava and water. */
    private static final NavProfile NAV = NavProfile.of(
        Free.swimmer()
            .alsoThrough(Cell.LAVA));

    public static final Behavior<EntityStradpole> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityStradpole>goalSelector()
                    .add(1, "swim", Swim::new)
                    .add(4, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .add(5, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .build(),
                // Thrown by a straddler, it flies as a projectile.
                ModernGoals.controls(mob -> mob.noAI || mob.isLaunched())))
        // AquaticMoveController(this, 1.4F).
        .motor(AquaticMotor.of(1.4F))
        .headOwnedByMob()
        .build();

    private UUID parentId;
    private EntityLivingBase parent;
    private int despawnTimer, ricochets, hopCooldown;
    private boolean noAI, transaction, impacting;
    public float swimPitch, prevSwimPitch;

    public EntityStradpole(World world) {
        super(world);
        setSize(.5F, .5F);
        isImmuneToFire = true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, (byte) 0);
        dataWatcher.addObject(22, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3F);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        if (!noAI && !isLaunched()) super.updateAITasks();
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean value) {
        noAI = value;
        Hosts.setNoAI(this, value);
        if (value) {
            setAttackTarget(null);
        }
    }

    public boolean isFromBucket() {
        return dataWatcher.getWatchableObjectByte(20) != 0;
    }

    public void setFromBucket(boolean v) {
        dataWatcher.updateObject(20, (byte) (v ? 1 : 0));
        if (v) func_110163_bv();
    }

    public boolean isDespawnSoon() {
        return dataWatcher.getWatchableObjectByte(21) != 0;
    }

    public void setDespawnSoon(boolean v) {
        dataWatcher.updateObject(21, (byte) (v ? 1 : 0));
        if (!v) despawnTimer = 0;
    }

    public boolean isLaunched() {
        return dataWatcher.getWatchableObjectByte(22) != 0;
    }

    public void setLaunched(boolean v) {
        dataWatcher.updateObject(22, (byte) (v ? 1 : 0));

    }

    public UUID getParentId() {
        return parentId;
    }

    public void setParentId(UUID id) {
        parentId = id;
        parent = null;
    }

    public EntityLivingBase getParent() {
        if (parent != null && !parent.isDead && parent.worldObj == worldObj) return parent;
        if (parentId != null && !worldObj.isRemote) for (Object o : worldObj.loadedEntityList) {
            Entity e = (Entity) o;
            if (e instanceof EntityLivingBase && !e.isDead && parentId.equals(e.getUniqueID()))
                return parent = (EntityLivingBase) e;
        }
        return null;
    }

    @Override
    public boolean handleWaterMovement() {
        inWater = worldObj.handleMaterialAcceleration(boundingBox.contract(.001, .001, .001), Material.water, this);
        if (inWater) {
            fallDistance = 0;
            extinguish();
        }
        return inWater;
    }

    public boolean isInLiquid() {
        return isInWater() || StraddlerLiquids.depth(this, Material.lava) > 0;
    }

    @Override
    public boolean handleLavaMovement() {
        return StraddlerLiquids.depth(this, Material.lava) > 0;
    }

    @Override
    public void onEntityUpdate() {
        setAir(300);
        super.onEntityUpdate();
        setAir(300);
    }

    @Override
    public boolean isBurning() {
        return false;
    }

    @Override
    protected void fall(float d) {}

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag();
    }

    @Override
    protected String getHurtSound() {
        return "game.neutral.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "game.neutral.die";
    }

    @Override
    protected float func_110146_f(float yaw, float amount) {
        renderYawOffset = rotationYaw;
        return amount;
    }

    public void shoot(double x, double y, double z, float speed, float inaccuracy) {
        double d = Math.sqrt(x * x + y * y + z * z);
        if (!Double.isFinite(d) || d < 1E-8 || !Float.isFinite(speed) || speed <= 0) return;
        motionX = (x / d + rand.nextGaussian() * .0075 * inaccuracy) * speed;
        motionY = (y / d + rand.nextGaussian() * .0075 * inaccuracy) * speed;
        motionZ = (z / d + rand.nextGaussian() * .0075 * inaccuracy) * speed;
        rotationYaw = (float) Math.toDegrees(Math.atan2(-motionX, motionZ));
        rotationPitch = 0;
        prevRotationYaw = renderYawOffset = rotationYawHead = prevRotationYawHead = rotationYaw;
        setDespawnSoon(true);
        setLaunched(true);
        velocityChanged = true;
        despawnTimer = ricochets = 0;
    }

    @Override
    public void onUpdate() {
        if (!worldObj.isRemote && isLaunched() && !isDead) traceProjectile();
        super.onUpdate();
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote) {
            if (isInLiquid()) {
                moveFlying(strafe, forward, getAIMoveSpeed());
                moveEntity(motionX, motionY, motionZ);
                motionX *= .9F;
                motionY *= .9F;
                motionZ *= .9F;
                if (getAttackTarget() == null) motionY -= .05;
            } else super.moveEntityWithHeading(strafe, forward);
        }
        double x = posX - prevPosX, z = posZ - prevPosZ;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (Math.min(1, (float) Math.sqrt(x * x + z * z) * 4) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevSwimPitch = swimPitch;
        float pitch = MathHelper
            .clamp_float((float) (-motionY * (isInLiquid() ? 2.5 : isLaunched() ? .1 : 1) * 180 / Math.PI), -55, 55);
        swimPitch += MathHelper.clamp_float(pitch - swimPitch, -5, 5);
        if (!worldObj.isRemote) {
            if (hopCooldown > 0) hopCooldown--;
            if (!noAI && !isLaunched() && onGround && !isInLiquid() && hopCooldown == 0) {
                motionX += (rand.nextFloat() * 2 - 1) * .2F;
                motionY = .5;
                motionZ += (rand.nextFloat() * 2 - 1) * .2F;
                onGround = false;
                velocityChanged = true;
                hopCooldown = 10;
                // Keep the existing facing through a flop. Random recoil must not own body yaw.
            }
            if (isDespawnSoon() && ++despawnTimer > 100) {
                worldObj.setEntityState(this, (byte) 79);
                setDead();
            }
            if (ticksExisted % 10 == 0) trace(
                "TICK",
                "pos=" + posX
                    + ","
                    + posY
                    + ","
                    + posZ
                    + " yaw="
                    + rotationYaw
                    + " pitch="
                    + swimPitch
                    + " motion="
                    + motionX
                    + ","
                    + motionY
                    + ","
                    + motionZ
                    + " launched="
                    + isLaunched()
                    + " life="
                    + despawnTimer);
        }
    }

    private void traceProjectile() {
        if (!Double.isFinite(motionX + motionY + motionZ) || !worldObj.checkChunksExist(
            MathHelper.floor_double(Math.min(posX, posX + motionX) - 1),
            0,
            MathHelper.floor_double(Math.min(posZ, posZ + motionZ) - 1),
            MathHelper.floor_double(Math.max(posX, posX + motionX) + 1),
            255,
            MathHelper.floor_double(Math.max(posZ, posZ + motionZ) + 1))) {
            setDead();
            return;
        }
        Vec3 start = Vec3.createVectorHelper(posX, posY + height * .5, posZ),
            end = start.addVector(motionX, motionY, motionZ);
        // 1.7.10's block trace moves the start it is given, which the entity checks below still need.
        MovingObjectPosition block = worldObj
            .func_147447_a(Vec3.createVectorHelper(start.xCoord, start.yCoord, start.zCoord), end, false, true, false);
        double nearest = block == null ? start.distanceTo(end) : start.distanceTo(block.hitVec);
        MovingObjectPosition result = block;
        for (Object o : worldObj.getEntitiesWithinAABBExcludingEntity(
            this,
            boundingBox.addCoord(motionX, motionY, motionZ)
                .expand(1, 1, 1))) {
            Entity e = (Entity) o;
            if (!e.isEntityAlive() || !e.canBeCollidedWith()
                || e instanceof EntityStraddler
                || e instanceof EntityStradpole) continue;
            if (e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage) continue;
            MovingObjectPosition hit = e.boundingBox.expand(.3, .3, .3)
                .calculateIntercept(start, end);
            if (hit != null && start.distanceTo(hit.hitVec) < nearest) {
                nearest = start.distanceTo(hit.hitVec);
                result = new MovingObjectPosition(e);
            }
        }
        if (result != null) onImpact(result);
    }

    void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote || impacting || !isLaunched()) return;
        impacting = true;
        try {
            if (hit.entityHit instanceof EntityLivingBase && !(hit.entityHit instanceof EntityStraddler)
                && !(hit.entityHit instanceof EntityStradpole)) {
                EntityLivingBase owner = getParent(), victim = (EntityLivingBase) hit.entityHit;
                if (owner == null || !victim.isEntityAlive()
                    || victim.worldObj != worldObj
                    || victim instanceof EntityPlayer && ((EntityPlayer) victim).capabilities.disableDamage) return;
                float hp = victim.getHealth() + victim.getAbsorptionAmount();
                double x = victim.motionX, y = victim.motionY, z = victim.motionZ;
                victim.attackEntityFrom(
                    new net.minecraft.util.EntityDamageSourceIndirect("mob", this, owner).setProjectile(),
                    3);
                if (victim.getHealth() + victim.getAbsorptionAmount() < hp) {
                    double dx = owner.posX - posX, dz = owner.posZ - posZ, d = Math.sqrt(dx * dx + dz * dz);
                    double scale = .7 * (1 - MathHelper.clamp_double(
                        victim.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                            .getAttributeValue(),
                        0,
                        1));
                    if (d > 1E-8 && scale > 0) {
                        victim.motionX = victim.motionX * .5 - dx / d * scale;
                        victim.motionZ = victim.motionZ * .5 - dz / d * scale;
                        if (victim.onGround) victim.motionY = Math.min(.4, victim.motionY * .5 + scale);
                        victim.velocityChanged = true;
                    }
                    trace("HIT", "target=" + victim.getEntityId() + " hp=" + victim.getHealth());
                } else {
                    victim.motionX = x;
                    victim.motionY = y;
                    victim.motionZ = z;
                }
                setLaunched(false);
            } else if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                if (hit.sideHit <= 1) motionY = -motionY;
                else if (hit.sideHit <= 3) motionZ = -motionZ;
                else motionX = -motionX;
                if (ticksExisted > 200 || ricochets > 20) setLaunched(false);
                else ricochets++;
                velocityChanged = true;
                trace("BOUNCE", "face=" + hit.sideHit + " count=" + ricochets);
            }
        } finally {
            impacting = false;
        }
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack stack = player.getHeldItem();
        if (stack == null || !isEntityAlive()) return super.interact(player);
        if (StraddlerRegistry.growable(stack)) return worldObj.isRemote || feed(player, stack);
        if (stack.getItem() == Items.lava_bucket) return worldObj.isRemote || capture(player, stack);
        return super.interact(player);
    }

    boolean feed(EntityPlayer player, ItemStack stack) {
        if (worldObj.isRemote || transaction || !fresh(player, stack)) return false;
        ItemStack original = stack.copy();
        transaction = true;
        try {
            if (rand.nextFloat() < .45F) {
                EntityStraddler adult = new EntityStraddler(worldObj);
                adult.setLocationAndAngles(posX, posY, posZ, rotationYaw, 0);
                if (hasCustomNameTag()) adult.setCustomNameTag(getCustomNameTag());
                if (isFromBucket() || isNoDespawnRequired()) adult.func_110163_bv();
                if (MinecraftForge.EVENT_BUS.post(new StraddlerEvent(StraddlerEvent.Kind.GROW, adult, player))
                    || !fresh(player, stack)
                    || !ItemStack.areItemStacksEqual(stack, original)
                    || !worldObj.getCollidingBoundingBoxes(adult, adult.boundingBox)
                        .isEmpty()
                    || !worldObj.spawnEntityInWorld(adult)) return false;
                if (!fresh(player, stack) || !ItemStack.areItemStacksEqual(stack, original)
                    || adult.isDead
                    || adult.worldObj != worldObj
                    || getDistanceSqToEntity(adult) > .01) {
                    adult.setDead();
                    return false;
                }
                if (!player.capabilities.isCreativeMode) stack.stackSize--;
                setDead();
                trace("GROW", "adult=" + adult.getEntityId());
            } else if (!player.capabilities.isCreativeMode) stack.stackSize--;
            return true;
        } finally {
            transaction = false;
        }
    }

    boolean capture(EntityPlayer player, ItemStack stack) {
        if (worldObj.isRemote || transaction || !fresh(player, stack) || stack.stackSize != 1) return false;
        ItemStack original = stack.copy();
        transaction = true;
        try {
            if (MinecraftForge.EVENT_BUS.post(new StraddlerEvent(StraddlerEvent.Kind.CAPTURE, this, player))
                || !fresh(player, stack)
                || !ItemStack.areItemStacksEqual(stack, original)) return false;
            ItemStack bucket = new ItemStack(ModItems.STRADPOLE_BUCKET);
            saveToBucket(bucket);
            if (player.capabilities.isCreativeMode) {
                // Inventory insertion is all-or-nothing for a single unstackable bucket; otherwise retain the fish.
                if (!player.inventory.addItemStackToInventory(bucket)) return false;
            } else player.setCurrentItemOrArmor(0, bucket);
            setDead();
            playSound("random.splash", 1, 1);
            trace("CAPTURE", "player=" + player.getEntityId());
            return true;
        } finally {
            transaction = false;
        }
    }

    private boolean fresh(EntityPlayer p, ItemStack s) {
        return isEntityAlive() && p.isEntityAlive()
            && p.worldObj == worldObj
            && p.getDistanceSqToEntity(this) <= 36
            && p.getHeldItem() == s
            && s.stackSize > 0;
    }

    public void saveToBucket(ItemStack bucket) {
        NBTTagCompound n = new NBTTagCompound();
        n.setFloat("Health", getHealth());
        n.setBoolean("NoAI", noAI);
        bucket.setTagCompound(n);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
    }

    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound()) {
            NBTTagCompound n = bucket.getTagCompound();
            if (n.hasKey("Health")) setHealth(MathHelper.clamp_float(n.getFloat("Health"), .01F, 4));
            setNoAI(n.getBoolean("NoAI"));
        }
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setFromBucket(true);
        setDespawnSoon(false);
        setLaunched(false);
        parentId = null;
        parent = null;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        if (parentId != null) n.setString("ParentUUID", parentId.toString());
        n.setBoolean("FromBucket", isFromBucket());
        n.setBoolean("DespawnSoon", isDespawnSoon());
        n.setBoolean("Launched", isLaunched());
        n.setBoolean("NoAI", noAI);
        n.setInteger("DespawnTimer", despawnTimer);
        n.setInteger("Ricochets", ricochets);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        try {
            parentId = UUID.fromString(n.getString("ParentUUID"));
        } catch (IllegalArgumentException e) {
            parentId = null;
        }
        setFromBucket(n.getBoolean("FromBucket"));
        setDespawnSoon(n.getBoolean("DespawnSoon"));
        setLaunched(n.getBoolean("Launched"));
        setNoAI(n.getBoolean("NoAI"));
        despawnTimer = MathHelper.clamp_int(n.getInteger("DespawnTimer"), 0, 101);
        ricochets = MathHelper.clamp_int(n.getInteger("Ricochets"), 0, 22);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        return (MobConfig.stradpoleSpawnRolls <= 1 || rand.nextInt(MobConfig.stradpoleSpawnRolls) == 0)
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.lava
            && worldObj.getBlock(x, y - 1, z)
                .getMaterial() != Material.lava
            && worldObj.isAirBlock(x, y + 1, z)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    public void handleHealthUpdate(byte b) {
        if (b == 79) for (int i = 0; i < 12; i++) worldObj.spawnParticle(
            "explode",
            posX + (rand.nextFloat() - .5) * width,
            posY + rand.nextFloat() * height,
            posZ + (rand.nextFloat() - .5) * width,
            0,
            0,
            0);
        else super.handleHealthUpdate(b);
    }

    public void trace(String event, String detail) {
        if (MobRewind.isDebugMode() && MobConfig.debugStraddler)
            MobRewind.LOG.info("[STRADPOLETRACE17] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }

    /** Room for it at a block of the liquid it swims in. */
    private boolean clearLiquid(int x, int y, int z) {
        return StraddlerLiquids.liquid(worldObj, x, y, z);
    }

    /**
     * Alex's Mobs' {@code StradpoleAISwim}: in lava or water, one check in ten, it swims to a spot of it up to 10
     * blocks off, or one time in three to the surface above it.
     */
    private static final class Swim extends ModernGoal<EntityStradpole> {

        private int x, y, z;

        Swim(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.noAI || mob.isLaunched()
                || mob.ridingEntity != null
                || !mob.isInLiquid()
                || mob.getAttackTarget() != null
                || random().nextInt(10) != 0) return false;
            int bx = MathHelper.floor_double(mob.posX), by = MathHelper.floor_double(mob.posY),
                bz = MathHelper.floor_double(mob.posZ);
            if (random().nextFloat() < .3F) {
                int surface = by;
                while (surface < 254 && StraddlerLiquids.liquid(mob.worldObj, bx, surface + 1, bz)) surface++;
                if (mob.worldObj.isAirBlock(bx, surface + 1, bz) && mob.worldObj.isAirBlock(bx, surface + 2, bz)
                    && mob.clearLiquid(bx, surface, bz)) {
                    x = bx;
                    y = surface;
                    z = bz;
                    return true;
                }
            }
            for (int i = 0; i < 16; i++) {
                int range = i == 0 ? 7 : 10, height = i == 0 ? 3 : 7;
                x = bx + random().nextInt(range * 2 + 1) - range;
                y = by + random().nextInt(height * 2 + 1) - height;
                z = bz + random().nextInt(range * 2 + 1) - range;
                if (mob.clearLiquid(x, y, z)) return true;
            }
            return false;
        }

        @Override
        public void start() {
            navigation().moveTo(x + .5, y, z + .5, 1.0D);
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.noAI && !mob.isLaunched() && !navigation().isDone();
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }
}
