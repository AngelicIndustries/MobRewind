/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;
import net.minecraftforge.common.MinecraftForge;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.mungus.MungusChangeEvent;
import industries.angelic.mobrewind.api.mungus.MungusRegistry;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.entity.ai.MungusGoals;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Passive mushroom carrier. Inventory and terrain changes run only on the authoritative server. */
public final class EntityMungus extends EntityAnimal
    implements IShearable, IModernBabyGrowthAnimal, IModernKnockbackEntity {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /**
     * Alex's Mobs' {@code registerGoals}, line for line on Behavioral, with its mushrooms from {@link MungusRegistry}.
     * As before, it tempts, forages, beams and wanders only while it isn't in love, reverting or under attack, and it
     * holds still while it reverts. Hurt, it calls on the bunfunguses about it.
     */
    public static final Behavior<EntityMungus> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityMungus>targetSelector()
                .add(1, "targetItems", p -> new MungusGoals.Food(p, NAV))
                .add(2, "alertBunfungus", p -> new MungusGoals.AlertBunfungus(p, NAV))
                .build(),
            ModernGoals.<EntityMungus>goalSelector()
                .add(0, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                .add(1, "float", p -> new FloatGoal<>(p, NAV))
                .add(2, "panic", p -> new PanicGoal<>(p, NAV, 1.25D))
                .add(
                    3,
                    "tempt",
                    p -> ModernGoals.onlyWhile(
                        EntityMungus::available,
                        new TemptGoal<EntityMungus>(p, NAV, 1.0D, item -> false, false) {

                            /**
                             * Alex's Mobs' {@code MungusAITemptMushroom}: its breeding food or a mushroom it can carry.
                             */
                            @Override
                            protected boolean shouldFollow(EntityPlayer candidate) {
                                ItemStack held = candidate.getHeldItem();
                                return held != null && (mob.isBreedingItem(held) || mob.accepts(held));
                            }
                        }))
                .add(5, "growMushrooms", p -> new MungusGoals.Grow(p, NAV))
                .add(6, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                .add(
                    7,
                    "wander",
                    p -> ModernGoals
                        .onlyWhile(EntityMungus::available, new AnimalAIWanderRanged<>(p, NAV, 60, 1.0D, 14, 7)))
                .add(8, "lookAt", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityLivingBase.class, 15.0F))
                .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls(EntityMungus::isReverting)))
        .walk(WalkProfile.NATURAL)
        .build();

    private static final int COUNT = 20, BLOCK = 21, META = 22, FLAGS = 23, BEAM_X = 24, BEAM_Y = 25, BEAM_Z = 26,
        SWELL = 27;
    public float swellProgress, prevSwellProgress;
    private int beamCounter, eggTime, suppression;
    private boolean transaction, exploded, potatoEscrow;

    public EntityMungus(World world) {
        super(world);
        setSize(.75F, 1.45F);
        eggTime = 24000 + rand.nextInt(24000);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(COUNT, 0);
        dataWatcher.addObject(BLOCK, 0);
        dataWatcher.addObject(META, 0);
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(BEAM_X, 0);
        dataWatcher.addObject(BEAM_Y, -1);
        dataWatcher.addObject(BEAM_Z, 0);
        dataWatcher.addObject(SWELL, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(15);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void knockBack(net.minecraft.entity.Entity source, float damage, double dx, double dz) {
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1E-8) return;
        double strength = .4 * (1 - MathHelper
            .clamp_double(getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue(), 0, 1));
        motionX = motionX * .5 - dx / length * strength;
        motionZ = motionZ * .5 - dz / length * strength;
        if (onGround) motionY = Math.min(.4, motionY * .5 + strength);
        isAirBorne = true;
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        double retain = 1 - MathHelper
            .clamp_double(getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue(), 0, 1);
        motionX = motionX * .5 + x * retain;
        motionZ = motionZ * .5 + z * retain;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        motionX = motionY = motionZ = 0;
        prevLimbSwingAmount = limbSwingAmount;
        float speed = Math.min(
            1,
            (float) Math.sqrt((posX - prevPosX) * (posX - prevPosX) + (posZ - prevPosZ) * (posZ - prevPosZ)) * 4);
        limbSwingAmount += (speed - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    public int getMushroomCount() {
        return dataWatcher.getWatchableObjectInt(COUNT);
    }

    public void setMushroomCount(int count) {
        dataWatcher.updateObject(COUNT, MathHelper.clamp_int(count, 0, 5));
    }

    public MungusRegistry.Mushroom getMushroom() {
        return MungusRegistry.fromBlock(
            Block.getBlockById(dataWatcher.getWatchableObjectInt(BLOCK)),
            dataWatcher.getWatchableObjectInt(META));
    }

    public void setMushroom(MungusRegistry.Mushroom mushroom) {
        dataWatcher.updateObject(BLOCK, mushroom == null ? 0 : Block.getIdFromBlock(mushroom.block));
        dataWatcher.updateObject(META, mushroom == null ? 0 : mushroom.metadata);
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | bit : flags & ~bit));
    }

    public boolean isAltOrder() {
        return flag(1);
    }

    public void setAltOrder(boolean value) {
        flag(1, value);
    }

    public boolean isReverting() {
        return flag(2);
    }

    public void setReverting(boolean value) {
        flag(2, value);
    }

    public ChunkCoordinates getBeamTarget() {
        int y = dataWatcher.getWatchableObjectInt(BEAM_Y);
        return y < 0 ? null
            : new ChunkCoordinates(
                dataWatcher.getWatchableObjectInt(BEAM_X),
                y,
                dataWatcher.getWatchableObjectInt(BEAM_Z));
    }

    public void setBeamTarget(ChunkCoordinates pos) {
        dataWatcher.updateObject(BEAM_X, pos == null ? 0 : pos.posX);
        dataWatcher.updateObject(BEAM_Z, pos == null ? 0 : pos.posZ);
        dataWatcher.updateObject(BEAM_Y, pos == null ? -1 : MathHelper.clamp_int(pos.posY, 0, 255));
        ignoreFrustumCheck = pos != null;
    }

    public int getBeamCounter() {
        return beamCounter;
    }

    public void setBeamCounter(int value) {
        beamCounter = MathHelper.clamp_int(value, -1200, 201);
    }

    public int getEggTime() {
        return eggTime;
    }

    public void setEggTime(int value) {
        eggTime = MathHelper.clamp_int(value, 1, 47999);
    }

    public void disableExplosion() {
        suppression = 200;
    }

    public int getExplosionSuppression() {
        return suppression;
    }

    public boolean fullyWarped() {
        return getMushroomCount() == 5 && getMushroom() != null && getMushroom().warped;
    }

    public boolean available() {
        return isEntityAlive() && !isInLove() && !isReverting() && getAITarget() == null;
    }

    public boolean accepts(ItemStack stack) {
        MungusRegistry.Mushroom m = MungusRegistry.fromItem(stack);
        return m != null && getMushroomCount() < 5 && (getMushroomCount() == 0 || m.same(getMushroom()));
    }

    public boolean event(MungusChangeEvent.Kind kind, EntityPlayer player, ItemStack stack, ChunkCoordinates pos) {
        return !MinecraftForge.EVENT_BUS.post(new MungusChangeEvent(this, kind, player, stack, pos));
    }

    private boolean feed(EntityPlayer player, EntityItem item) {
        if (worldObj.isRemote || transaction || !isEntityAlive()) return false;
        ItemStack stack = player != null ? player.getHeldItem() : item.getEntityItem();
        if (!accepts(stack)) return false;
        int count = getMushroomCount();
        MungusRegistry.Mushroom m = MungusRegistry.fromItem(stack), old = getMushroom();
        int size = stack.stackSize;
        transaction = true;
        try {
            if (!event(MungusChangeEvent.Kind.FEED, player, stack, null) || !isEntityAlive()
                || getMushroomCount() != count
                || getMushroom() != old
                || !accepts(stack)
                || stack.stackSize != size) return false;
            if (player != null ? player.getHeldItem() != stack : item.isDead || item.getEntityItem() != stack)
                return false;
            if (player == null || !player.capabilities.isCreativeMode) stack.stackSize--;
            if (item != null) {
                if (stack.stackSize <= 0) item.setDead();
                else item.setEntityItemStack(stack);
            }
            setMushroom(m);
            setMushroomCount(count + 1);
            if (player != null) setReverting(false);
            playSound(m.block.stepSound.func_150496_b(), 1, getSoundPitch());
            trace("feed");
            return true;
        } finally {
            transaction = false;
        }
    }

    public boolean takeFood(EntityItem item) {
        return item != null && !item.isDead && getDistanceSqToEntity(item) < 2.25 && feed(null, item);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack stack = player.getHeldItem();
        if (stack == null) return super.interact(player);
        if (stack.stackSize <= 0) return false;
        if (stack.getItem() == Items.shears) {
            if (!worldObj.isRemote) shear(player, stack);
            return true;
        }
        if (stack.getItem() == Items.poisonous_potato && !isChild()) {
            if (!worldObj.isRemote && !transaction
                && !isReverting()
                && !potatoEscrow
                && MobConfig.mungusBiomeTransformationType == 2
                && MungusWorldActions.canRevert(this)) {
                transaction = true;
                try {
                    int size = stack.stackSize;
                    if (event(MungusChangeEvent.Kind.REVERT, player, stack, null) && isEntityAlive()
                        && player.getHeldItem() == stack
                        && stack.stackSize == size
                        && !isReverting()) {
                        setReverting(true);
                        swellProgress = 0;
                        if (!player.capabilities.isCreativeMode) {
                            stack.stackSize--;
                            potatoEscrow = true;
                        }
                        trace("revert_start");
                    }
                } finally {
                    transaction = false;
                }
            }
            return true;
        }
        if (accepts(stack)) {
            if (!worldObj.isRemote) feed(player, null);
            return true;
        }
        return super.interact(player);
    }

    public boolean shear(EntityPlayer player, ItemStack tool) {
        if (worldObj.isRemote || transaction || !isEntityAlive() || getMushroomCount() == 0) return false;
        int count = getMushroomCount();
        MungusRegistry.Mushroom old = getMushroom();
        transaction = true;
        try {
            if (!event(MungusChangeEvent.Kind.SHEAR, player, tool, null) || !isEntityAlive()
                || count != getMushroomCount()
                || old != getMushroom()
                || player != null && player.getHeldItem() != tool) return false;
            setMushroomCount(count - 1);
            if (count == 1) {
                setMushroom(null);
                setBeamTarget(null);
                beamCounter = Math.min(-1200, beamCounter);
            }
            if (player != null && !player.capabilities.isCreativeMode) tool.damageItem(1, player);
            playSound("mob.sheep.shear", 1, 1);
            trace("shear");
            return true;
        } finally {
            transaction = false;
        }
    }

    @Override
    public boolean isShearable(ItemStack tool, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return isEntityAlive() && getMushroomCount() > 0;
    }

    @Override
    public ArrayList<ItemStack> onSheared(ItemStack tool, net.minecraft.world.IBlockAccess world, int x, int y, int z,
        int fortune) {
        shear(null, tool);
        return new ArrayList<>();
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return MungusRegistry.breedable(stack);
    }

    @Override
    public EntityMungus createChild(EntityAgeable parent) {
        return new EntityMungus(worldObj);
    }

    private void randomMushrooms() {
        setMushroom(
            MungusRegistry.fromBlock(
                rand.nextBoolean() ? net.minecraft.init.Blocks.red_mushroom : net.minecraft.init.Blocks.brown_mushroom,
                0));
        setMushroomCount(rand.nextInt(2));
        setAltOrder(rand.nextBoolean());
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        randomMushrooms();
        return data;
    }

    @Override
    public void onLivingUpdate() {
        prevSwellProgress = swellProgress;
        super.onLivingUpdate();
        if (worldObj.isRemote) {
            swellProgress = dataWatcher.getWatchableObjectFloat(SWELL);
            particles();
            return;
        }
        if (suppression > 0) suppression--;
        if (isReverting()) {
            setBeamTarget(null);
            if (MobConfig.mungusBiomeTransformationType != 2) {
                setReverting(false);
                swellProgress = 0;
            } else if ((swellProgress += .5F) >= 10) {
                if (MungusWorldActions.burst(this, true)) potatoEscrow = false;
                setReverting(false);
                swellProgress = 0;
            }
        } else if (isEntityAlive() && swellProgress > 0) swellProgress = Math.max(0, swellProgress - 1);
        dataWatcher.updateObject(SWELL, swellProgress);
        if (potatoEscrow && !isReverting()) refundPotato();
        if (!isEntityAlive()) return;
        ChunkCoordinates p = getBeamTarget();
        if (p != null) {
            MungusRegistry.Mushroom m = getMushroom();
            if (m == null || getMushroomCount() == 0
                || !available()
                || !MungusGoals.visible(this, p)
                || !m.matches(worldObj, p.posX, p.posY, p.posZ)) {
                setBeamTarget(null);
            } else {
                if (beamCounter % 20 == 0) playSound("mobrewind:mungus_laser_loop", 1, 1);
                if (++beamCounter > 200) {
                    if (!transaction) {
                        transaction = true;
                        try {
                            if (MungusWorldActions.grow(this, p)) {
                                trace("grow");
                            }
                        } finally {
                            transaction = false;
                        }
                    }
                    setBeamTarget(null);
                    beamCounter = -1200;
                }
            }
        }
        if (beamCounter < 0) beamCounter++;
        if (!isChild() && --eggTime <= 0) {
            dropSpore();
        }
        if (ticksExisted % 100 == 0) trace("tick");
    }

    private void dropSpore() {
        if (transaction) {
            eggTime = 1;
            return;
        }
        transaction = true;
        try {
            ItemStack stack = new ItemStack(ModItems.MUNGAL_SPORES);
            EntityItem drop = new EntityItem(worldObj, posX, posY, posZ, stack);
            drop.delayBeforeCanPickup = 10;
            if (event(MungusChangeEvent.Kind.SPORE, null, stack, null) && isEntityAlive()
                && !isChild()
                && worldObj.spawnEntityInWorld(drop)) {
                eggTime = 24000 + rand.nextInt(24000);
                trace("spore");
            } else eggTime = 20;
        } finally {
            transaction = false;
        }
    }

    @Override
    protected void onDeathUpdate() {
        if (!worldObj.isRemote && potatoEscrow) {
            setReverting(false);
            refundPotato();
            if (potatoEscrow && deathTime >= 19) return;
        }
        if (getMushroomCount() >= 5 && !isChild() && suppression <= 0 && MobConfig.mungusBiomeTransformationType > 0) {
            swellProgress++;
            if (!worldObj.isRemote && deathTime == 18 && !exploded) {
                exploded = true;
                MungusWorldActions.burst(this, false);
                trace("death_burst");
            }
        }
        super.onDeathUpdate();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float before = getHealth() + getAbsorptionAmount();
        double mx = motionX, my = motionY, mz = motionZ;
        EntityLivingBase revenge = getAITarget();
        EntityPlayer hitBy = attackingPlayer;
        int recent = recentlyHit;
        boolean result = super.attackEntityFrom(source, amount);
        if (!worldObj.isRemote && getHealth() + getAbsorptionAmount() < before) {
            setBeamTarget(null);
            beamCounter = Math.min(beamCounter, -1200);
            if (source.getEntity() instanceof EntityLivingBase)
                MungusRegistry.alert(this, (EntityLivingBase) source.getEntity());
            trace("hurt");
        } else if (!worldObj.isRemote) {
            motionX = mx;
            motionY = my;
            motionZ = mz;
            setRevengeTarget(revenge);
            attackingPlayer = hitBy;
            recentlyHit = recent;
        }
        return result;
    }

    private void particles() {
        ChunkCoordinates p = getBeamTarget();
        if (p == null) return;
        for (int i = 0; i < 3; i++) {
            double t = rand.nextDouble();
            worldObj.spawnParticle(
                "townaura",
                posX + (p.posX + .5 - posX) * t,
                posY + getEyeHeight() + (p.posY + .15 - posY - getEyeHeight()) * t,
                posZ + (p.posZ + .5 - posZ) * t,
                0,
                0,
                0);
        }
    }

    @Override
    public float getEyeHeight() {
        return height * .78F;
    }

    private void refundPotato() {
        if (transaction || worldObj.isRemote) return;
        transaction = true;
        try {
            EntityItem refund = new EntityItem(worldObj, posX, posY, posZ, new ItemStack(Items.poisonous_potato));
            refund.delayBeforeCanPickup = 10;
            if (worldObj.spawnEntityInWorld(refund)) potatoEscrow = false;
        } finally {
            transaction = false;
        }
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:mungus_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:mungus_hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:mungus_hurt";
    }

    @Override
    protected void dropFewItems(boolean hit, int looting) {}

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return worldObj.provider.dimensionId == 0 && MungusRegistry.habitat(SpawnTerrain.biome(this))
            && worldObj.getBlock(x, y - 1, z)
                .isOpaqueCube()
            && (MobConfig.mungusSpawnRolls <= 1 || rand.nextInt(MobConfig.mungusSpawnRolls) == 0)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("MushroomCount", getMushroomCount());
        MungusRegistry.Mushroom m = getMushroom();
        if (m != null) {
            tag.setString("MushroomBlock", Block.blockRegistry.getNameForObject(m.block));
            tag.setInteger("MushroomMeta", m.metadata);
        }
        tag.setBoolean("AltMush", isAltOrder());
        tag.setInteger("BeamCounter", beamCounter);
        tag.setInteger("EggTime", eggTime);
        tag.setInteger("ExplosionSuppression", suppression);
        tag.setBoolean("Reverting", isReverting());
        tag.setBoolean("PotatoEscrow", potatoEscrow);
        tag.setBoolean("HasExploded", exploded);
        tag.setFloat("Swell", swellProgress);
        ChunkCoordinates p = getBeamTarget();
        if (p != null) {
            tag.setInteger("BeamX", p.posX);
            tag.setInteger("BeamY", p.posY);
            tag.setInteger("BeamZ", p.posZ);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setMushroom(
            MungusRegistry.fromBlock(
                (Block) Block.blockRegistry.getObject(tag.getString("MushroomBlock")),
                tag.getInteger("MushroomMeta")));
        setMushroomCount(getMushroom() == null ? 0 : tag.getInteger("MushroomCount"));
        setAltOrder(tag.getBoolean("AltMush"));
        setBeamCounter(tag.getInteger("BeamCounter"));
        if (tag.hasKey("EggTime")) setEggTime(tag.getInteger("EggTime"));
        suppression = MathHelper.clamp_int(tag.getInteger("ExplosionSuppression"), 0, 200);
        setReverting(tag.getBoolean("Reverting"));
        potatoEscrow = tag.getBoolean("PotatoEscrow");
        exploded = tag.getBoolean("HasExploded");
        float swell = tag.getFloat("Swell");
        swellProgress = prevSwellProgress = Float.isFinite(swell) ? MathHelper.clamp_float(swell, 0, 20) : 0;
        dataWatcher.updateObject(SWELL, swellProgress);
        if (tag.hasKey("BeamY") && getMushroomCount() > 0
            && tag.getInteger("BeamY") >= 0
            && tag.getInteger("BeamY") < 256
            && getDistanceSq(tag.getInteger("BeamX"), tag.getInteger("BeamY"), tag.getInteger("BeamZ")) < 1024)
            setBeamTarget(
                new ChunkCoordinates(tag.getInteger("BeamX"), tag.getInteger("BeamY"), tag.getInteger("BeamZ")));
        else setBeamTarget(null);
    }

    public void trace(String event) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("MungusTrace"))
            MobRewind.LOG.info(
                "[MungusTrace] event={} id={} pos={},{},{} count={} beam={} counter={} swell={} revert={} suppression={}",
                event,
                getEntityId(),
                posX,
                posY,
                posZ,
                getMushroomCount(),
                getBeamTarget(),
                beamCounter,
                swellProgress,
                isReverting(),
                suppression);
    }
}
