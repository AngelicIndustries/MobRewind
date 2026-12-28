/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldInfo;

import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.AvoidEntityGoal;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' rain frog: a round little desert frog, in three colours, that comes out in the rain. It burrows into
 * sand, puffs itself up and squeaks when hurt or dug up with a shovel, snaps up insects, and dances to a record, after
 * which it turns the weather.
 */
public final class EntityRainFrog extends EntityAnimal implements TargetsDroppedItems {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' rain frog goals. */
    public static final Behavior<EntityRainFrog> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityRainFrog>targetSelector()
                    .add(1, "targetItems", p -> new CreatureAITargetItems<>(p, NAV, false))
                    .build(),
                ModernGoals.<EntityRainFrog>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "tempt", p -> new TemptGoal<>(p, NAV, 1.0D, EntityRainFrog::insect, false))
                    .add(2, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(
                        3,
                        "avoidRattlesnake",
                        p -> new AvoidEntityGoal<>(p, NAV, EntityRattlesnake.class, 9.0F, 1.3D, 1.0D))
                    .add(5, "burrow", p -> new Burrow(p, NAV))
                    .add(6, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 20, 1.0D, 10, 7))
                    .add(7, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 10.0F))
                    .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(mob -> mob.isBurrowed() || mob.getDanceTime() > 0)))
        .walk(WalkProfile.NATURAL)
        .build();

    private static final int VARIANT = 20, STANCE = 21, ATTACK = 22, DANCE = 23, FLAGS = 24;
    private static final int BURROWED = 1, DISTURBED = 2;
    /** How far it hears a jukebox from, and how far it strays from one before it stops dancing. */
    private static final int JUKEBOX_REACH = 3, JUKEBOX_LEAVE = 15;

    public float prevBurrowProgress, burrowProgress, prevDanceProgress, danceProgress, prevAttackProgress,
        attackProgress, prevStanceProgress, stanceProgress;
    private int burrowCooldown, weatherCooldown, listenCooldown;
    private ChunkCoordinates jukebox;

    public EntityRainFrog(World world) {
        super(world);
        setSize(.55F, .5F);
    }

    /** What it eats and breeds on: maggots, mosquito larvae and leafcutter ant pupae. */
    public static boolean insect(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        return item == ModItems.MAGGOT || item == ModItems.MOSQUITO_LARVA || item == ModItems.LEAFCUTTER_ANT_PUPA;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(VARIANT, 0);
        dataWatcher.addObject(STANCE, 0);
        dataWatcher.addObject(ATTACK, 0);
        dataWatcher.addObject(DANCE, 0);
        dataWatcher.addObject(FLAGS, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(6);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | mask : flags & ~mask));
    }

    public boolean isBurrowed() {
        return flag(BURROWED);
    }

    public void setBurrowed(boolean burrowed) {
        flag(BURROWED, burrowed);
    }

    /** Dug up, bred or otherwise disturbed by a player: it no longer despawns. */
    public boolean isDisturbed() {
        return flag(DISTURBED);
    }

    public void setDisturbed(boolean disturbed) {
        flag(DISTURBED, disturbed);
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT);
    }

    public void setVariant(int variant) {
        dataWatcher.updateObject(VARIANT, MathHelper.clamp_int(variant, 0, 2));
    }

    /** Ticks left puffed up in its defensive stance. */
    public int getStanceTime() {
        return dataWatcher.getWatchableObjectInt(STANCE);
    }

    public void setStanceTime(int ticks) {
        dataWatcher.updateObject(STANCE, ticks);
    }

    /** Ticks left of its tongue snap. */
    public int getAttackTime() {
        return dataWatcher.getWatchableObjectInt(ATTACK);
    }

    public void setAttackTime(int ticks) {
        dataWatcher.updateObject(ATTACK, ticks);
    }

    public int getDanceTime() {
        return dataWatcher.getWatchableObjectInt(DANCE);
    }

    public void setDanceTime(int ticks) {
        dataWatcher.updateObject(DANCE, ticks);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return insect(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityRainFrog frog = new EntityRainFrog(worldObj);
        frog.setVariant(getVariant());
        frog.setDisturbed(true);
        return frog;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setVariant(rand.nextInt(3));
        return super.onSpawnWithEgg(data);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevBurrowProgress = burrowProgress;
        prevDanceProgress = danceProgress;
        prevAttackProgress = attackProgress;
        prevStanceProgress = stanceProgress;
        burrowProgress = MathHelper.clamp_float(burrowProgress + (isBurrowed() ? .5F : -.5F), 0, 5);
        if (burrowCooldown > 0) burrowCooldown--;
        if (getStanceTime() > 0) {
            if (!worldObj.isRemote) setStanceTime(getStanceTime() - 1);
            stanceProgress = Math.min(5, stanceProgress + 1);
        } else stanceProgress = Math.max(0, stanceProgress - 1);
        if (getAttackTime() > 0) {
            if (!worldObj.isRemote) setAttackTime(getAttackTime() - 1);
            attackProgress = Math.min(5, attackProgress + 2.5F);
        } else attackProgress = Math.max(0, attackProgress - .5F);
        danceProgress = MathHelper.clamp_float(danceProgress + (getDanceTime() > 0 ? 1 : -1), 0, 5);
        if (worldObj.isRemote) return;
        if (getDanceTime() > 0) {
            setBurrowed(false);
            setDanceTime(getDanceTime() - 1);
            if (getDanceTime() == 1 && weatherCooldown <= 0) changeWeather();
        }
        if (weatherCooldown > 0) weatherCooldown--;
        listenToJukebox();
    }

    /**
     * A record put in a jukebox within 3 blocks sets it dancing for 12 to 22 seconds, unless it turned the weather in
     * the last two days or so; the dance stops when the record comes out or it is 15 blocks off.
     */
    private void listenToJukebox() {
        if (jukebox != null && (!Jukeboxes.playing(worldObj, jukebox.posX, jukebox.posY, jukebox.posZ)
            || getDistanceSq(jukebox.posX + .5, jukebox.posY + .5, jukebox.posZ + .5)
                > JUKEBOX_LEAVE * JUKEBOX_LEAVE)) {
            jukebox = null;
            setDanceTime(0);
        }
        if (jukebox != null || --listenCooldown > 0) return;
        listenCooldown = 20;
        jukebox = Jukeboxes.playingNear(worldObj, posX, posY, posZ, JUKEBOX_REACH);
        if (jukebox != null && weatherCooldown == 0) setDanceTime(240 + rand.nextInt(200));
    }

    /** Rain if it was clear, clear if it was raining, for 20 to 30 minutes. */
    private void changeWeather() {
        int time = 24000 + 1200 * rand.nextInt(10);
        WorldInfo info = worldObj.getWorldInfo();
        info.setRaining(!worldObj.isRaining());
        info.setRainTime(time);
        info.setThundering(false);
        info.setThunderTime(time);
        weatherCooldown = time + 24000;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall) return false;
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && source.getSourceOfDamage() instanceof EntityLivingBase) {
            if (getStanceTime() <= 0) setStanceTime(30 + rand.nextInt(20));
            setBurrowed(false);
        }
        return hurt;
    }

    @Override
    protected boolean canDespawn() {
        return !isDisturbed();
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (super.interact(player)) return true;
        ItemStack stack = player.getCurrentEquippedItem();
        if (stack == null || !(stack.getItem() instanceof ItemSpade) || !isBurrowed() && isDisturbed()) return false;
        if (!worldObj.isRemote) {
            livingSoundTime = 1000;
            if (!player.capabilities.isCreativeMode) stack.damageItem(1, player);
            setStanceTime(20 + rand.nextInt(30));
            setBurrowed(false);
            setDisturbed(true);
            burrowCooldown += 150 + rand.nextInt(120);
            playSound("dig.sand", getSoundVolume(), getSoundPitch());
        }
        return true;
    }

    /** Burrowed or dancing it stays put; in water it paddles and slowly sinks. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
        float swing = limbSwing, amount = limbSwingAmount;
        if (isBurrowed() || getDanceTime() > 0) strafe = forward = 0;
        if (!worldObj.isRemote && isInWater() && !isBurrowed() && getDanceTime() <= 0) {
            moveFlying(strafe, forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            motionX *= .9;
            motionY *= .9;
            motionZ *= .9;
            if (getAttackTarget() == null) motionY -= .005;
        } else super.moveEntityWithHeading(strafe, forward);
        limbSwing = swing;
        limbSwingAmount = amount;
        MobLocomotion.updateHorizontalGait(this);
    }

    @Override
    public void onFindTarget(EntityItem item) {
        setBurrowed(false);
        burrowCooldown += 50;
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return insect(stack);
    }

    @Override
    public void onGetItem(EntityItem item) {
        setAttackTime(10);
        heal(2);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY) - 1,
            z = MathHelper.floor_double(posZ);
        return (MobConfig.rainFrogSpawnRolls <= 1 || rand.nextInt(MobConfig.rainFrogSpawnRolls) == 0)
            && (worldObj.getWorldInfo()
                .isRaining()
                || worldObj.getWorldInfo()
                    .isThundering())
            && worldObj.getBlock(x, y, z) == Blocks.sand
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    protected String getLivingSound() {
        return getStanceTime() > 0 ? getHurtSound() : "mobrewind:entity.rain_frog.idle";
    }

    @Override
    public int getTalkInterval() {
        return getStanceTime() > 0 ? 10 : 80;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.rain_frog.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Disturbed", isDisturbed());
        tag.setInteger("Variant", getVariant());
        tag.setInteger("WeatherCooldown", weatherCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setDisturbed(tag.getBoolean("Disturbed"));
        setVariant(tag.getInteger("Variant"));
        weatherCooldown = tag.getInteger("WeatherCooldown");
    }

    /** Whether it stands on sand. */
    private boolean onSand() {
        return worldObj.getBlock(
            MathHelper.floor_double(posX),
            MathHelper.floor_double(boundingBox.minY - .2),
            MathHelper.floor_double(posZ)) == Blocks.sand;
    }

    /**
     * Alex's Mobs' {@code AIBurrow}: now and then, with sand within 4 blocks, it walks onto it and burrows for up to
     * 300 of its goal ticks, then waits 6 to 66 seconds before it does again. Flags: move.
     *
     * <p>
     * Better than the original: it gives up sand it finds no path to, where Alex's Mobs' frog walks at it for good.
     */
    static final class Burrow extends ModernGoal<EntityRainFrog> {

        private int sandX, sandY = -1, sandZ;
        private int burrowedTime;

        Burrow(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.isBurrowed() || mob.burrowCooldown != 0 || random().nextInt(200) != 0) return false;
            burrowedTime = 0;
            return findSand();
        }

        @Override
        public boolean canContinueToUse() {
            return burrowedTime < 300 && (mob.isBurrowed() || sandY >= 0);
        }

        /** The first sand from its feet down a block and 4 out, as Alex's Mobs walks the box. */
        private boolean findSand() {
            int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
                z = MathHelper.floor_double(mob.posZ);
            for (int dz = -4; dz <= 4; dz++) for (int dy = -1; dy <= 0; dy++)
                for (int dx = -4; dx <= 4; dx++) if (mob.worldObj.getBlock(x + dx, y + dy, z + dz) == Blocks.sand) {
                    sandX = x + dx;
                    sandY = y + dy;
                    sandZ = z + dz;
                    return true;
                }
            sandY = -1;
            return false;
        }

        @Override
        public void tick() {
            if (mob.isBurrowed()) {
                burrowedTime++;
                if (!mob.onSand()) mob.setBurrowed(false);
            } else if (sandY >= 0) {
                boolean path = navigation().moveTo(sandX + .5, sandY + 1, sandZ + .5, 1.0D);
                if (mob.onSand()) {
                    mob.setBurrowed(true);
                    navigation().stop();
                    // It digs in where it stands, rather than sliding on as Alex's Mobs' frog does.
                    moveControl().launch(0, mob.motionY, 0);
                    sandY = -1;
                } else if (!path) sandY = -1;
            }
        }

        @Override
        public void stop() {
            mob.setBurrowed(false);
            mob.burrowCooldown = 120 + random().nextInt(1200);
            sandY = -1;
        }
    }
}
