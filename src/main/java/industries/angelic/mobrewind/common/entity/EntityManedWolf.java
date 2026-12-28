/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.Controls;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.block.TileEntityLeafcutterAnthill;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' maned wolf: a shy savanna canid that breeds on chicken and rabbit. Fed an apple, or finding one, it
 * shakes off a stench for five seconds or so that lures the animals within 16 blocks to it and makes a leafcutter
 * anthill within 10 blocks grow its fungus. It dances by a jukebox playing a record. Named Plummet or Ender, it
 * wears its ender coat.
 */
public final class EntityManedWolf extends EntityAnimal implements TargetsDroppedItems {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' maned wolf goals. */
    public static final Behavior<EntityManedWolf> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityManedWolf>targetSelector()
                    .add(1, "targetItems", p -> new CreatureAITargetItems<>(p, NAV, false, 30))
                    .build(),
                ModernGoals.<EntityManedWolf>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "panic", p -> new PanicGoal<>(p, NAV, 1.5D))
                    .add(2, "anthill", p -> new SeekAnthill(p, NAV))
                    .add(2, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(3, "tempt", p -> new TemptGoal<>(p, NAV, 1.1D, EntityManedWolf::anyFood, false))
                    .add(4, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1.0D, 60))
                    .add(5, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.0D))
                    .add(6, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .add(7, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(mob -> mob.isDancing() || mob.danceProgress > 0)))
        .walk(WalkProfile.NATURAL)
        .build();

    private static final int SHAKING = 20, DANCING = 21;
    /** How far it hears a jukebox from, and how far it strays from one before it stops dancing. */
    private static final int JUKEBOX_REACH = 3, JUKEBOX_LEAVE = 15;
    private static final int ANTHILL_REACH = 10;

    public float prevEarPitch, earPitch, prevEarYaw, earYaw, prevDanceProgress, danceProgress, prevShakeProgress,
        shakeProgress;
    private float targetEarPitch, targetEarYaw;
    private int earCooldown, listenCooldown;
    private ChunkCoordinates jukebox;
    private TileEntityLeafcutterAnthill anthill;

    public EntityManedWolf(World world) {
        super(world);
        setSize(.9F, 1.26F);
    }

    /** What it breeds on: chicken and rabbit, raw or cooked. */
    public static boolean breedingFood(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        if (item == Items.chicken || item == Items.cooked_chicken) return true;
        Object name = Item.itemRegistry.getNameForObject(item);
        return "etfuturum:rabbit".equals(name) || "etfuturum:cooked_rabbit".equals(name);
    }

    /** What makes it stink: an apple. */
    public static boolean stenchFood(ItemStack stack) {
        return stack != null && stack.getItem() == Items.apple;
    }

    public static boolean anyFood(ItemStack stack) {
        return breedingFood(stack) || stenchFood(stack);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SHAKING, 0);
        dataWatcher.addObject(DANCING, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(16);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public int getShakingTime() {
        return dataWatcher.getWatchableObjectInt(SHAKING);
    }

    public void setShakingTime(int ticks) {
        dataWatcher.updateObject(SHAKING, Math.max(0, ticks));
    }

    public boolean isShaking() {
        return getShakingTime() > 0;
    }

    public boolean isDancing() {
        return dataWatcher.getWatchableObjectByte(DANCING) != 0;
    }

    public void setDancing(boolean dancing) {
        dataWatcher.updateObject(DANCING, (byte) (dancing ? 1 : 0));
    }

    /** Named Plummet or Ender, it wears the ender coat. */
    public boolean isEnder() {
        if (!hasCustomNameTag()) return false;
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(getCustomNameTag());
        if (name == null) return false;
        name = name.toLowerCase(java.util.Locale.ROOT);
        return name.contains("plummet") || name.contains("ender");
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return breedingFood(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityManedWolf(worldObj);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (super.interact(player)) return true;
        ItemStack stack = player.getCurrentEquippedItem();
        if (!stenchFood(stack) || isShaking() || getHeldItem() != null) return false;
        if (!worldObj.isRemote) {
            eatEffect(stack);
            if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            startShaking();
        }
        return true;
    }

    private void startShaking() {
        setShakingTime(100 + rand.nextInt(30));
        anthill = findAnthill();
    }

    /** A few crumbs of what it eats, at its mouth. */
    private void eatEffect(ItemStack stack) {
        float angle = (float) Math.toRadians(renderYawOffset), radius = width * .65F;
        ((WorldServer) worldObj).func_147487_a(
            "iconcrack_" + Item.getIdFromItem(stack.getItem()) + "_" + stack.getItemDamage(),
            posX + radius * MathHelper.sin((float) Math.PI + angle),
            posY + height * .6F,
            posZ + radius * MathHelper.cos(angle),
            2 + rand.nextInt(2),
            0,
            0,
            0,
            .02);
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return anyFood(stack) && !isShaking();
    }

    @Override
    public void onGetItem(EntityItem item) {
        ItemStack stack = item.getEntityItem();
        eatEffect(stack);
        if (stenchFood(stack)) startShaking();
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.maned_wolf.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.maned_wolf.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return (MobConfig.manedWolfSpawnRolls <= 1 || rand.nextInt(MobConfig.manedWolfSpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevEarPitch = earPitch;
        prevEarYaw = earYaw;
        prevDanceProgress = danceProgress;
        prevShakeProgress = shakeProgress;
        danceProgress = MathHelper.clamp_float(danceProgress + (isDancing() ? 1 : -1), 0, 5);
        shakeProgress = MathHelper.clamp_float(shakeProgress + (isShaking() ? 1 : -1), 0, 5);
        if (worldObj.isRemote) {
            updateEars();
            if (isShaking()) MobRewind.proxy.manedWolfStench(this);
            return;
        }
        listenToJukebox();
        int shaking = getShakingTime();
        if (shaking > 0) {
            setShakingTime(--shaking);
            if (shaking % 5 == 0) attractAnimals();
            // Growth follows the countdown even when another goal owns movement, including the tick it hits zero.
            if (shaking % 20 == 0) {
                if (!anthillStands()) anthill = findAnthill();
                if (anthill != null
                    && getDistanceSq(anthill.xCoord + .5, anthill.yCoord + .5, anthill.zCoord + .5) < 36)
                    anthill.growFungus();
            }
        } else anthill = null;
    }

    /**
     * Its ears twitch about at random. Alex's Mobs works them out on the server and sends them every tick; they
     * only show, so the client works them out itself.
     */
    private void updateEars() {
        float pitchDistance = Math.abs(targetEarPitch - earPitch), yawDistance = Math.abs(targetEarYaw - earYaw);
        if (earCooldown <= 0 && rand.nextInt(30) == 0 && pitchDistance <= .1F && yawDistance <= .1F) {
            targetEarPitch = rand.nextFloat() * 60 - 30;
            targetEarYaw = rand.nextFloat() * 60 - 30;
            earCooldown = 8 + rand.nextInt(15);
        }
        if (pitchDistance > .1F) earPitch += Math.signum(targetEarPitch - earPitch) * Math.min(pitchDistance, 4);
        if (yawDistance > .1F) earYaw += Math.signum(targetEarYaw - earYaw) * Math.min(yawDistance, 4);
        if (earCooldown > 0) earCooldown--;
    }

    /** It dances while a jukebox within 3 blocks holds a record, until the record is out or it is 15 blocks off. */
    private void listenToJukebox() {
        if (jukebox != null && (!Jukeboxes.playing(worldObj, jukebox.posX, jukebox.posY, jukebox.posZ)
            || getDistanceSq(jukebox.posX + .5, jukebox.posY + .5, jukebox.posZ + .5)
                > JUKEBOX_LEAVE * JUKEBOX_LEAVE)) {
            jukebox = null;
            setDancing(false);
        }
        if (jukebox != null || --listenCooldown > 0) return;
        listenCooldown = 20;
        jukebox = Jukeboxes.playingNear(worldObj, posX, posY, posZ, JUKEBOX_REACH);
        if (jukebox != null) setDancing(true);
    }

    /**
     * Every animal within 16 blocks but other maned wolves and pets told to sit drops what it was after and heads
     * toward it.
     */
    private void attractAnimals() {
        for (Object o : worldObj.getEntitiesWithinAABB(EntityAnimal.class, boundingBox.expand(16, 8, 16))) {
            EntityAnimal animal = (EntityAnimal) o;
            if (animal instanceof EntityManedWolf
                || animal instanceof EntityTameable && ((EntityTameable) animal).isSitting()) continue;
            animal.setAttackTarget(null);
            animal.setRevengeTarget(null);
            lure(animal);
        }
    }

    /**
     * Sends the animal to a spot up to 20 blocks toward it: through its brain's controls if a brain runs it, else
     * through its own navigator.
     */
    private void lure(EntityCreature animal) {
        Controls controls = Controls.of(animal);
        if (controls != null) {
            Vec3 spot = RandomPos.towards(
                animal,
                controls.navigation()
                    .profile(),
                20,
                7,
                RandomPos.Where.LAND,
                posX,
                posZ);
            if (spot != null) controls.navigation()
                .moveTo(spot.xCoord, spot.yCoord, spot.zCoord, 1.5);
        } else {
            Vec3 spot = RandomPositionGenerator
                .findRandomTargetBlockTowards(animal, 20, 7, Vec3.createVectorHelper(posX, posY, posZ));
            if (spot != null) animal.getNavigator()
                .tryMoveToXYZ(spot.xCoord, spot.yCoord, spot.zCoord, 1.5);
        }
    }

    private boolean anthillStands() {
        return anthill != null && !anthill.isInvalid() && anthill.getWorldObj() == worldObj;
    }

    /** The nearest leafcutter anthill within 10 blocks, or null. */
    private TileEntityLeafcutterAnthill findAnthill() {
        List<TileEntityLeafcutterAnthill> hills = TileEntityLeafcutterAnthill
            .nearby(worldObj, posX, posY, posZ, ANTHILL_REACH);
        return hills.isEmpty() ? null : hills.get(0);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Shaking", getShakingTime());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setShakingTime(tag.getInteger("Shaking"));
    }

    /**
     * Go to the anthill while shaking. The stench grows fungus independently of navigation. Flags: move.
     */
    static final class SeekAnthill extends ModernGoal<EntityManedWolf> {

        SeekAnthill(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.isShaking() && mob.anthillStands();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            TileEntityLeafcutterAnthill hill = mob.anthill;
            if (hill == null) return;
            int shaking = mob.getShakingTime();
            if (shaking % 5 == 0) navigation().moveTo(hill.xCoord + .5, hill.yCoord + 1, hill.zCoord + .5, 1.0D);
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }
}
