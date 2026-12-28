/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' cosmic cod: a fish that swims through the End's air in schools of up to fifteen, now and then balling
 * up around its leader. Hurt one and the whole school blinks away together. Water hurts it, as it does endermen. An
 * empty bucket scoops one up.
 * <p>
 * Alex's Mobs' lone fish drift down and north-west for a lopsided roll, and a school may blink out under the world;
 * here they wander evenly and blink only within it.
 */
public final class EntityCosmicCod extends EntityLiving implements Bucketable {

    private static final NavProfile NAV = NavProfile.of(Free.flyer())
        .direct();

    /** Alex's Mobs' cosmic cod goals. */
    public static final Behavior<EntityCosmicCod> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityCosmicCod>goalSelector()
                    .add(0, "swimIdle", SwimIdleGoal::new)
                    .add(1, "followLeader", FollowLeaderGoal::new)
                    .build(),
                ModernGoals.controls()))
        // FlightMoveController(this, 1, false, true).
        .motor(
            FlightMotor.of(
                FlightMotor.Profile.thrust(1.0F)
                    .facingTarget(false)
                    .withYSupport()))
        .build();

    private static final int FISH_PITCH = 20, FROM_BUCKET = 21;

    /** Its pitch on the server, unrounded by what is sent. */
    private float fishPitch;

    public float prevFishPitch;
    private int baitballCooldown, circleTime, maxCircleTime = 300, teleportIn, groupSize = 1;
    private int[] circlePos;
    private EntityCosmicCod groupLeader;
    /** Snapped up by a wild cosmaw, it leaves nothing behind. */
    boolean eaten;

    public EntityCosmicCod(World world) {
        super(world);
        setSize(.85F, .4F);
        baitballCooldown = 100 + rand.nextInt(100);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FISH_PITCH, 0F);
        dataWatcher.addObject(FROM_BUCKET, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.35F);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public float getFishPitch() {
        return dataWatcher.getWatchableObjectFloat(FISH_PITCH);
    }

    private void setFishPitch(float pitch) {
        fishPitch = pitch;
        Entities.syncAngle(this, FISH_PITCH, pitch);
    }

    public boolean isFromBucket() {
        return dataWatcher.getWatchableObjectByte(FROM_BUCKET) != 0;
    }

    private void setFromBucket(boolean fromBucket) {
        dataWatcher.updateObject(FROM_BUCKET, (byte) (fromBucket ? 1 : 0));
    }

    public boolean isGroupLeader() {
        return groupSize > 1;
    }

    public boolean hasGroupLeader() {
        return groupLeader != null && groupLeader.isEntityAlive();
    }

    public boolean isCircling() {
        return circlePos != null && circleTime < maxCircleTime;
    }

    private boolean canGroupGrow() {
        return isGroupLeader() && groupSize < 15;
    }

    private void joinLeader(EntityCosmicCod leader) {
        groupLeader = leader;
        leader.groupSize++;
    }

    private void leaveGroup() {
        if (groupLeader != null) groupLeader.groupSize--;
        groupLeader = null;
    }

    /** It takes the ambient cap, as Alex's Mobs' ambient category does, though it isn't a bat. */
    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        if (forSpawnCount && isNoDespawnRequired()) return false;
        return type == EnumCreatureType.ambient;
    }

    /** Spawned together, a school follows its first fish. */
    private static final class School implements IEntityLivingData {

        final EntityCosmicCod leader;

        School(EntityCosmicCod leader) {
            this.leader = leader;
        }
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        if (data instanceof School) joinLeader(((School) data).leader);
        else data = new School(this);
        super.onSpawnWithEgg(null);
        return data;
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return (MobConfig.cosmicCodSpawnRolls <= 1 || rand.nextInt(MobConfig.cosmicCodSpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 7;
    }

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag();
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.cosmic_cod.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.COSMIC_COD_SPAWN_EGG);
    }

    /** A cosmic cod, and now and then bone meal. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (eaten) return;
        dropItem(ModItems.COSMIC_COD, 1);
        if (rand.nextFloat() < .05F) entityDropItem(new ItemStack(Items.dye, 1, 15), 0);
    }

    /** An empty bucket scoops it up: it lives in air, not water. */
    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != Items.bucket || !isEntityAlive()) return super.interact(player);
        if (worldObj.isRemote) return true;
        ItemStack filled = saveToBucket();
        if (player.capabilities.isCreativeMode) {
            if (!player.inventory.addItemStackToInventory(filled)) player.entityDropItem(filled, 0);
        } else if (--held.stackSize <= 0) player.setCurrentItemOrArmor(0, filled);
        else if (!player.inventory.addItemStackToInventory(filled)) player.entityDropItem(filled, 0);
        playSound("game.neutral.swim.splash", .5F, 1.2F);
        setDead();
        return true;
    }

    @Override
    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.COSMIC_COD_BUCKET);
        NBTTagCompound data = new NBTTagCompound(), tag = new NBTTagCompound();
        writeEntityToNBT(data);
        tag.setTag("CosmicCodData", data);
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    @Override
    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound() && bucket.getTagCompound()
            .hasKey("CosmicCodData"))
            readEntityFromNBT(
                bucket.getTagCompound()
                    .getCompoundTag("CosmicCodData"));
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setFromBucket(true);
    }

    /** Hurt, it and its school blink away a quarter second later. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!super.attackEntityFrom(source, amount)) return false;
        teleportIn = 5;
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevFishPitch = getFishPitch();
        if (worldObj.isRemote) return;
        // Its pitch follows its rise and fall, easing back level as it swims on.
        float pitch = fishPitch + (float) (prevPosY - posY) * 10 * 3;
        pitch = MathHelper.clamp_float(pitch, -60, 40);
        float swim = (float) ((Math.abs(motionX) + Math.abs(motionZ)) * 6) / 3;
        if (pitch > 2) pitch -= swim * Math.abs(pitch) / 90;
        if (pitch < -2) pitch += swim * Math.abs(pitch) / 90;
        if (pitch > 2) pitch -= 1;
        else if (pitch < -2) pitch += 1;
        setFishPitch(pitch);
        if (baitballCooldown > 0) baitballCooldown--;
        if (isWet()) attackEntityFrom(DamageSource.drown, 1);
        if (teleportIn > 0 && --teleportIn == 0) blinkWithSchool();
    }

    private void blinkWithSchool() {
        List<?> school = worldObj.getEntitiesWithinAABB(EntityCosmicCod.class, boundingBox.expand(8, 8, 8));
        double x = posX + (rand.nextDouble() - .5) * 64, y = posY + rand.nextInt(64) - 32,
            z = posZ + (rand.nextDouble() - .5) * 64;
        if (!isEntityAlive() || !teleport(x, y, z)) return;
        circlePos = null;
        baitballCooldown = 5;
        for (Object o : school) {
            EntityCosmicCod cod = (EntityCosmicCod) o;
            if (cod == this) continue;
            cod.baitballCooldown = 5;
            cod.teleport(x, y, z);
        }
    }

    /** Alex's Mobs' teleport: only into open air, never water, and never out of the world into the void. */
    boolean teleport(double x, double y, double z) {
        int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
        if (by < 1 || by >= worldObj.getHeight() || !worldObj.isAirBlock(bx, by, bz)) return false;
        EnderTeleportEvent event = new EnderTeleportEvent(this, x, y, z, 0);
        if (MinecraftForge.EVENT_BUS.post(event)) return false;
        playSound("mob.endermen.portal", 1, 1);
        setPositionAndUpdate(event.targetX, event.targetY, event.targetZ);
        return true;
    }

    /** It swims through the air, never falling. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote) {
            double drag = isInWater() ? .8 : .91;
            AirTravel.travel(this, drag, drag);
        }
        MobLocomotion.updateHorizontalGait(this);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("FromBucket", isFromBucket());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFromBucket(tag.getBoolean("FromBucket"));
    }

    /**
     * Alex's Mobs' cosmic cod {@code AISwimIdle}: a leader now and then balls its school up around itself for twenty
     * seconds, each fish circling closer as it goes; a lone fish drifts about.
     */
    private static final class SwimIdleGoal extends ModernGoal<EntityCosmicCod> {

        private float circleDistance = 5;
        private boolean clockwise;

        SwimIdleGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            return mob.isGroupLeader() || !mob.hasGroupLeader() || mob.groupLeader.circlePos != null;
        }

        @Override
        public void tick() {
            if (mob.circleTime > mob.maxCircleTime) {
                mob.circleTime = 0;
                mob.circlePos = null;
            }
            if (mob.circlePos != null && mob.circleTime <= mob.maxCircleTime) {
                mob.circleTime++;
                float progress = 1 - (float) mob.circleTime / mob.maxCircleTime,
                    angle = .17453292F * (clockwise ? -mob.circleTime : mob.circleTime),
                    radius = circleDistance * progress + .75F;
                moveControl().setWantedPosition(
                    mob.circlePos[0] + .5 + radius * MathHelper.sin(angle),
                    Math.max(mob.circlePos[1] + random().nextInt(4) - 2, 1),
                    mob.circlePos[2] + .5 + radius * progress * MathHelper.cos(angle),
                    1.0D);
            } else if (mob.isGroupLeader()) {
                if (mob.baitballCooldown == 0) {
                    mob.baitballCooldown = 120 + random().nextInt(100);
                    mob.circleTime = 0;
                    mob.maxCircleTime = 360 + random().nextInt(80);
                    circleDistance = 1 + random().nextFloat();
                    clockwise = random().nextBoolean();
                    mob.circlePos = new int[] { MathHelper.floor_double(mob.posX),
                        MathHelper.floor_double(mob.posY) + 1, MathHelper.floor_double(mob.posZ) };
                }
            } else if (random().nextInt(40) != 0 && mob.hasGroupLeader()) {
                EntityCosmicCod leader = mob.groupLeader;
                if (leader.circlePos != null && mob.circlePos == null) {
                    mob.circlePos = leader.circlePos;
                    mob.circleTime = leader.circleTime;
                    mob.maxCircleTime = leader.maxCircleTime;
                    circleDistance = 1 + random().nextFloat();
                    clockwise = random().nextBoolean();
                }
            } else {
                // Alex's Mobs rolls -2 to 1 here, so a lone fish drifts down and to the north-west.
                moveControl().setWantedPosition(
                    mob.posX + random().nextInt(5) - 2,
                    mob.posY + (mob.posY < 1 ? 1 : random().nextInt(5) - 2),
                    mob.posZ + random().nextInt(5) - 2,
                    1.0D);
            }
        }
    }

    /**
     * Alex's Mobs' {@code CosmicCodAIFollowLeader}: every five seconds or so a lone fish joins the nearest school that
     * has room, or gathers the lone fish around it into one, and keeps up with its leader within eleven blocks.
     */
    private static final class FollowLeaderGoal extends ModernGoal<EntityCosmicCod> {

        private int nextStartTick, timeToRecalcPath;

        FollowLeaderGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.noneOf(Flag.class));
        }

        private int nextStartTick() {
            return (100 + random().nextInt(100) % 20) / 2;
        }

        @Override
        public boolean canUse() {
            if (mob.isGroupLeader() || mob.isCircling()) return false;
            if (mob.hasGroupLeader()) return true;
            if (nextStartTick == 0) nextStartTick = nextStartTick();
            if (--nextStartTick > 0) return false;
            nextStartTick = nextStartTick();
            List<?> near = mob.worldObj.getEntitiesWithinAABB(EntityCosmicCod.class, mob.boundingBox.expand(8, 8, 8));
            EntityCosmicCod leader = mob;
            for (Object o : near) if (((EntityCosmicCod) o).canGroupGrow()) {
                leader = (EntityCosmicCod) o;
                break;
            }
            for (Object o : near) {
                EntityCosmicCod cod = (EntityCosmicCod) o;
                if (cod == leader || cod.hasGroupLeader() || cod.isGroupLeader() || leader.groupSize >= 15) continue;
                cod.joinLeader(leader);
            }
            return mob.hasGroupLeader();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.hasGroupLeader() && mob.getDistanceSqToEntity(mob.groupLeader) <= 121 && !mob.isCircling();
        }

        @Override
        public void start() {
            timeToRecalcPath = 0;
        }

        @Override
        public void stop() {
            mob.leaveGroup();
        }

        @Override
        public void tick() {
            if (--timeToRecalcPath > 0 || !mob.hasGroupLeader()) return;
            timeToRecalcPath = 5;
            moveControl().setWantedPosition(mob.groupLeader.posX, mob.groupLeader.posY, mob.groupLeader.posZ, 1.0D);
        }
    }
}
