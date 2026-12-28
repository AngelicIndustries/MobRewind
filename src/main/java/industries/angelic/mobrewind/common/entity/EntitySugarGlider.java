/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.behavioral.compat.alexsmobs.Follower;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.alexsmobs.goal.FlyingAIFollowOwner;
import industries.angelic.behavioral.compat.modern.Controls;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.SitWhenOrderedToGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' sugar glider: a small tameable marsupial that climbs trees and walls, clings to them, and glides down
 * from them. A tamed adult clinging to leaves forages them for saplings, fruit and odds and ends; its owner can carry
 * it on their head, where it slows their falls.
 */
public final class EntitySugarGlider extends EntityTameable implements Follower {

    /** It walks, and paths up walls it climbs. */
    private static final NavProfile NAV = NavProfile.of(
        Ground.walker()
            .climbing(false, true)
            .avoidingWater(true));

    /** Alex's Mobs' sugar glider goals. */
    public static final Behavior<EntitySugarGlider> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntitySugarGlider>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                .add(1, "sit", p -> new SitWhenOrderedToGoal<>(p, NAV))
                .add(2, "followOwner", p -> new FlyingAIFollowOwner<>(p, NAV, 1.0D, 5.0F, 2.0F, true))
                .add(
                    3,
                    "tempt",
                    p -> new TemptGoal<EntitySugarGlider>(p, NAV, 1.1D, EntitySugarGlider::tempting, false) {

                        @Override
                        public void start() {
                            super.start();
                            mob.setAttachmentFacing(ForgeDirection.DOWN);
                        }
                    })
                .add(4, "breed", p -> new BreedGoal<EntitySugarGlider>(p, NAV, 0.8D) {

                    @Override
                    public void start() {
                        super.start();
                        mob.setAttachmentFacing(ForgeDirection.DOWN);
                    }
                })
                .add(5, "glide", GlideGoal::new)
                .add(6, "panic", p -> new PanicGoal<>(p, NAV, 1.0D))
                .add(7, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 100, 1.0D, 10, 7))
                .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .add(9, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls(mob -> mob.ridingEntity != null)))
        .walk(WalkProfile.NATURAL)
        .motor(SwitchMotor.flying(EntitySugarGlider::isGliding, FlightMotor.Profile.thrust(1)))
        // On its owner's head it turns with them.
        .rotationOwnedByMobWhile(mob -> mob.ridingEntity instanceof EntityPlayer)
        .build();

    private static final List<Predicate<ItemStack>> TAMING_FOODS = new ArrayList<>(),
        BREEDING_FOODS = new ArrayList<>();
    private static final List<Forage> FORAGE = new ArrayList<>();
    private static boolean forageDefaults;
    static {
        // Alex's Mobs tames it with sweet berries and breeds it on honeycomb, neither in 1.7.10 without Et Futurum.
        registerTamingFood(s -> s.getItem() == Items.apple);
        registerBreedingFood(s -> s.getItem() == Items.sugar);
    }

    private static final int FACE = 20, FLAGS = 21, FORAGING = 22, COMMAND = 23;
    private static final ForgeDirection[] FACES = { ForgeDirection.DOWN, ForgeDirection.NORTH, ForgeDirection.EAST,
        ForgeDirection.SOUTH, ForgeDirection.WEST };

    public float glideProgress, prevGlideProgress, forageProgress, prevForageProgress, sitProgress, prevSitProgress,
        attachChangeProgress = 5, prevAttachChangeProgress = 5;
    public ForgeDirection prevAttachment = ForgeDirection.DOWN;
    private ForgeDirection observedAttachment = ForgeDirection.DOWN;
    private boolean stopClimbing;
    private int forageCooldown, rideCooldown;

    public EntitySugarGlider(World world) {
        super(world);
        setSize(.8F, .45F);
        stepHeight = 1;
    }

    /** Lets an item tame it, besides apples. */
    public static void registerTamingFood(Predicate<ItemStack> food) {
        TAMING_FOODS.add(food);
    }

    /** Lets an item breed it, besides sugar. */
    public static void registerBreedingFood(Predicate<ItemStack> food) {
        BREEDING_FOODS.add(food);
    }

    /** Adds an item to what it forages from leaves, with a weight among the others. */
    public static void registerForage(int weight, ItemStack stack) {
        FORAGE.add(new Forage(weight, stack));
    }

    public static boolean tamingFood(ItemStack stack) {
        return matches(TAMING_FOODS, stack);
    }

    public static boolean breedingFood(ItemStack stack) {
        return matches(BREEDING_FOODS, stack);
    }

    private static boolean tempting(ItemStack stack) {
        return tamingFood(stack) || breedingFood(stack);
    }

    /** Alex's Mobs' insect items, which heal it once tamed. */
    public static boolean insect(ItemStack stack) {
        return stack != null && (stack.getItem() == ModItems.MAGGOT || stack.getItem() == ModItems.MOSQUITO_LARVA
            || stack.getItem() == ModItems.LEAFCUTTER_ANT_PUPA);
    }

    private static boolean matches(List<Predicate<ItemStack>> foods, ItemStack stack) {
        if (stack == null) return false;
        for (Predicate<ItemStack> food : foods) if (food.test(stack)) return true;
        return false;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FACE, (byte) ForgeDirection.DOWN.ordinal());
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(FORAGING, 0);
        dataWatcher.addObject(COMMAND, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public ForgeDirection getAttachmentFacing() {
        return ForgeDirection.getOrientation(dataWatcher.getWatchableObjectByte(FACE));
    }

    void setAttachmentFacing(ForgeDirection face) {
        dataWatcher.updateObject(FACE, (byte) face.ordinal());
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        byte b = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? b | bit : b & ~bit));
    }

    public boolean isBesideClimbableBlock() {
        return flag(1);
    }

    public boolean isGliding() {
        return flag(2);
    }

    void setGliding(boolean gliding) {
        flag(2, gliding && AirTravel.canFly(this));
    }

    public int getForagingTime() {
        return dataWatcher.getWatchableObjectInt(FORAGING);
    }

    private void setForagingTime(int time) {
        dataWatcher.updateObject(FORAGING, time);
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int command) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(command, 0, 2));
        aiSit.setSitting(command == 2);
    }

    /** Whether it was told to stay. */
    public boolean orderedToSit() {
        return getCommand() == 2;
    }

    @Override
    public boolean shouldFollow() {
        return getCommand() == 1;
    }

    /**
     * Alex's Mobs' {@code followEntity}: from five blocks off it leaps and glides at its owner's face, hopping up off
     * the ground; nearer it walks.
     */
    @Override
    public boolean followEntity(EntityTameable self, EntityLivingBase owner, double speed, Controls controls) {
        if (getDistanceToEntity(owner) >= 5 && !isChild() && AirTravel.canFly(this)) {
            double f = onGround ? .9 : .5, dx = owner.posX - posX,
                dy = owner.boundingBox.minY + owner.height * .85 - posY, dz = owner.posZ - posZ,
                length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < 1E-4) return true;
            controls.move()
                .launch(
                    dx / length * f,
                    dy / length * f + (onGround ? .4 : 0),
                    dz / length * f,
                    (float) Math.toDegrees(Math.atan2(dz, dx)) - 90);
            setGliding(true);
        } else {
            setGliding(!onGround);
            controls.navigation()
                .moveTo(owner, speed);
        }
        return true;
    }

    @Override
    public boolean isOnLadder() {
        return isBesideClimbableBlock() && !isGliding() && !stopClimbing && !orderedToSit();
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return breedingFood(stack);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntitySugarGlider && other != this && isInLove() && other.isInLove();
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntitySugarGlider(worldObj);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source != DamageSource.inWall && super.attackEntityFrom(source, amount);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.sugar_glider.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.sugar_glider.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.SUGAR_GLIDER_SPAWN_EGG);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        Block below = worldObj.getBlock(x, y - 1, z);
        return (MobConfig.sugarGliderSpawnRolls <= 1 || rand.nextInt(MobConfig.sugarGliderSpawnRolls) == 0)
            && (below == Blocks.grass || below.isLeaves(worldObj, x, y - 1, z) || below.isWood(worldObj, x, y - 1, z))
            && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    private static void consume(EntityPlayer p, ItemStack s) {
        if (!p.capabilities.isCreativeMode && --s.stackSize <= 0)
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
    }

    @Override
    public boolean interact(EntityPlayer p) {
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() == Items.name_tag && held.hasDisplayName()) return false;
        if (held != null && held.getItem() == ModItems.SUGAR_GLIDER_SPAWN_EGG) return held.getItem()
            .itemInteractionForEntity(held, p, this);
        if (!isTamed() && tamingFood(held)) {
            if (!worldObj.isRemote) {
                consume(p, held);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
                boolean success = rand.nextInt(2) == 0;
                if (success) {
                    setTamed(true);
                    func_152115_b(
                        p.getUniqueID()
                            .toString());
                }
                worldObj.setEntityState(this, (byte) (success ? 7 : 6));
            }
            return true;
        }
        if (isTamed() && insect(held)) {
            if (getHealth() >= getMaxHealth()) return false;
            if (!worldObj.isRemote) {
                consume(p, held);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
                heal(5);
            }
            return true;
        }
        if (super.interact(p)) return true;
        if (!isTamed() || !func_152114_e(p) || isBreedingItem(held)) return false;
        if (worldObj.isRemote) return true;
        if (p.isSneaking() && p.riddenByEntity == null && ridingEntity == null) {
            mountEntity(p);
            rideCooldown = 20;
            return true;
        }
        setCommand((getCommand() + 1) % 3);
        p.addChatMessage(
            new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        stepHeight = 1;
        prevGlideProgress = glideProgress;
        prevForageProgress = forageProgress;
        prevSitProgress = sitProgress;
        prevAttachChangeProgress = attachChangeProgress;
        glideProgress = MathHelper.clamp_float(glideProgress + (isGliding() ? 2.5F : -2.5F), 0, 5);
        forageProgress = MathHelper.clamp_float(forageProgress + (getForagingTime() > 0 ? 1 : -1), 0, 5);
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() && !isInWater() && onGround ? 1 : -1), 0, 5);
        ForgeDirection face = getAttachmentFacing();
        if (observedAttachment != face) {
            prevAttachment = observedAttachment;
            observedAttachment = face;
            attachChangeProgress = prevAttachChangeProgress = 0;
        }
        if (prevAttachment != face) {
            if (attachChangeProgress < 5) attachChangeProgress++;
            else prevAttachment = face;
        } else attachChangeProgress = 5;
        if (worldObj.isRemote) {
            if (getForagingTime() > 0 && rand.nextInt(2) == 0) forageParticles();
            return;
        }
        if (isGliding()) {
            if (onGround || face != ForgeDirection.DOWN) setGliding(false);
            else {
                motionX *= .99;
                motionY *= .5;
                motionZ *= .99;
            }
        }
        flag(1, isCollidedHorizontally);
        updateAttachment();
        // Clinging to a wall it presses against it and hangs there.
        face = getAttachmentFacing();
        if (face != ForgeDirection.DOWN) {
            if (!isCollidedHorizontally) {
                motionX += face.offsetX * .1;
                motionZ += face.offsetZ * .1;
            }
            if (!onGround && motionY < 0) motionY *= .5;
            if (!isGliding()) {
                motionX *= .6;
                motionY *= .4;
                motionZ *= .6;
            }
        }
        forage(face);
        if (rideCooldown > 0) rideCooldown--;
    }

    /** Alex's Mobs' attachment: the nearest face it could stand on, below or beside it, when off the ground. */
    private void updateAttachment() {
        ForgeDirection next = ForgeDirection.DOWN;
        if (!onGround && !orderedToSit()
            && !isInWater()
            && !handleLavaMovement()
            && !isGliding()
            && ridingEntity == null) {
            int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
            double best = 100;
            for (ForgeDirection d : FACES) {
                int bx = x + d.offsetX, by = y + d.offsetY, bz = z + d.offsetZ;
                double dx = bx + .5 - posX, dy = by + .5 - posY, dz = bz + .5 - posZ,
                    distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (distance < best && canClingTo(bx, by, bz, d)) {
                    best = distance;
                    next = d;
                }
            }
            if (best > width * .5 + .7) next = ForgeDirection.DOWN;
        }
        setAttachmentFacing(next);
    }

    /** Whether the block in direction {@code d} has a face toward it, as leaves and logs do. */
    private boolean canClingTo(int x, int y, int z, ForgeDirection d) {
        if (!worldObj.blockExists(x, y, z)) return false;
        AxisAlignedBB box = worldObj.getBlock(x, y, z)
            .getCollisionBoundingBoxFromPool(worldObj, x, y, z);
        if (box == null) return false;
        switch (d) {
            case DOWN:
                return box.maxY >= y + .999;
            case NORTH:
                return box.maxZ >= z + .999;
            case SOUTH:
                return box.minZ <= z + .001;
            case WEST:
                return box.maxX >= x + .999;
            case EAST:
                return box.minX <= x + .001;
            default:
                return false;
        }
    }

    private boolean shouldForage() {
        return isTamed() && !isChild() && forageCooldown == 0;
    }

    /**
     * A tamed adult on leaves forages them for five seconds, then drops what it found. Alex's Mobs never counts its
     * cooldown down, so it forages once; here it forages again after seven or fourteen minutes.
     */
    private void forage(ForgeDirection face) {
        if (forageCooldown > 0) forageCooldown--;
        int x = MathHelper.floor_double(posX) + face.offsetX, y = MathHelper.floor_double(posY) + face.offsetY,
            z = MathHelper.floor_double(posZ) + face.offsetZ;
        Block block = worldObj.getBlock(x, y, z);
        if (!shouldForage() || !block.isLeaves(worldObj, x, y, z)) {
            setForagingTime(0);
            return;
        }
        if (getForagingTime() < 100) {
            setForagingTime(getForagingTime() + 1);
            return;
        }
        ItemStack loot = forageLoot(block, worldObj.getBlockMetadata(x, y, z));
        if (loot != null) {
            EntityItem item = entityDropItem(loot, 0);
            if (item != null) {
                item.motionX *= .2;
                item.motionY *= .2;
                item.motionZ *= .2;
            }
        }
        forageCooldown = 8000 + 8000 * rand.nextInt(2);
        setForagingTime(0);
    }

    /** One in ten a rare find of that tree, one in four more its sapling, else odds and ends. */
    ItemStack forageLoot(Block leaves, int meta) {
        float roll = rand.nextFloat();
        List<ItemStack> rares = new ArrayList<>();
        ItemStack sapling = null;
        if (leaves == Blocks.leaves) {
            sapling = new ItemStack(Blocks.sapling, 1, meta & 3);
            if ((meta & 3) == 0) rares.add(new ItemStack(Items.apple));
            if ((meta & 3) == 3) {
                rares.add(new ItemStack(ModItems.BANANA));
                rares.add(new ItemStack(ModItems.LEAFCUTTER_ANT_PUPA));
                rares.add(new ItemStack(Items.dye, 1, 3));
            }
        } else if (leaves == Blocks.leaves2 && (meta & 3) < 2) {
            sapling = new ItemStack(Blocks.sapling, 1, 4 + (meta & 3));
            if ((meta & 3) == 0) rares.add(new ItemStack(ModItems.ACACIA_BLOSSOM));
        }
        if (roll < .1F && !rares.isEmpty()) return rares.get(rand.nextInt(rares.size()));
        if (roll < .25F && sapling != null) return sapling;
        int total = 0;
        for (Forage f : forage()) total += f.weight;
        if (total <= 0) return null;
        int pick = rand.nextInt(total);
        for (Forage f : forage()) if ((pick -= f.weight) < 0) return f.stack.copy();
        return null;
    }

    /** Alex's Mobs' sugar glider reward table, without the items 1.7.10 lacks; Et Futurum adds some back. */
    private static List<Forage> forage() {
        if (!forageDefaults) {
            forageDefaults = true;
            List<Forage> defaults = new ArrayList<>();
            defaults.add(new Forage(5, new ItemStack(ModItems.MAGGOT)));
            defaults.add(new Forage(45, new ItemStack(Items.stick)));
            defaults.add(new Forage(3, new ItemStack(Blocks.vine)));
            defaults.add(new Forage(7, new ItemStack(Items.wheat_seeds)));
            defaults.add(new Forage(2, new ItemStack(Blocks.tallgrass, 1, 2)));
            defaults.add(new Forage(10, new ItemStack(Items.feather)));
            defaults.add(new Forage(7, new ItemStack(Items.arrow)));
            defaults.add(new Forage(10, new ItemStack(Items.egg)));
            defaults.add(new Forage(2, new ItemStack(ModItems.BEAR_FUR)));
            defaults.add(new Forage(3, new ItemStack(ModItems.COCKROACH_WING)));
            defaults.add(new Forage(1, new ItemStack(ModItems.MOOSE_ANTLER)));
            defaults.add(new Forage(3, new ItemStack(ModItems.COCKROACH_OOTHECA)));
            defaults.add(new Forage(9, new ItemStack(Blocks.web)));
            FORAGE.addAll(0, defaults);
        }
        return FORAGE;
    }

    private void forageParticles() {
        ForgeDirection face = getAttachmentFacing();
        int x = MathHelper.floor_double(posX) + face.offsetX, y = MathHelper.floor_double(posY) + face.offsetY,
            z = MathHelper.floor_double(posZ) + face.offsetZ;
        Block block = worldObj.getBlock(x, y, z);
        if (block.getMaterial() == net.minecraft.block.material.Material.air) return;
        String particle = "blockcrack_" + Block.getIdFromBlock(block) + "_" + worldObj.getBlockMetadata(x, y, z);
        for (int i = 0, n = 4 + rand.nextInt(2); i < n; i++) worldObj.spawnParticle(
            particle,
            x + rand.nextFloat(),
            y + rand.nextFloat(),
            z + rand.nextFloat(),
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        boolean clinging = getAttachmentFacing() != ForgeDirection.DOWN && !isGliding();
        float swing = limbSwing, amount = limbSwingAmount;
        // During a glide or wall hold, client gravity would pull it off its interpolated path.
        if (!worldObj.isRemote || !clinging && !isGliding()) {
            if (orderedToSit()) strafe = forward = 0;
            if (isInWater() && motionY > 0) motionY *= .5;
            super.moveEntityWithHeading(strafe, forward);
            if (clinging) motionY += .08 * .98;
        }
        prevLimbSwingAmount = amount;
        // Its legs move as it climbs, too.
        double dx = posX - prevPosX, dy = (posY - prevPosY) * 2, dz = posZ - prevPosZ;
        limbSwingAmount = amount + (Math.min(1, (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * 6) - amount) * .4F;
        limbSwing = swing + limbSwingAmount;
    }

    /** On its owner's head it sits still and slows their falls; it hops off when they sneak. */
    @Override
    public void updateRidden() {
        Entity vehicle = ridingEntity;
        if (!(vehicle instanceof EntityPlayer) || !isTamed() || !func_152114_e((EntityPlayer) vehicle)) {
            super.updateRidden();
            return;
        }
        if (!vehicle.isEntityAlive()) {
            mountEntity(null);
            return;
        }
        motionX = motionY = motionZ = 0;
        onUpdate();
        if (ridingEntity == null) return;
        EntityPlayer player = (EntityPlayer) vehicle;
        rotationYaw = player.rotationYaw;
        rotationYawHead = renderYawOffset = prevRotationYawHead = player.rotationYawHead;
        setPosition(player.posX, player.boundingBox.maxY + .1, player.posZ);
        limbSwing = limbSwingAmount = prevLimbSwingAmount = 0;
        // Modern Slow Falling: gravity of 0.01 instead of 0.08 on the way down, and no fall damage.
        if (player.motionY < 0) player.motionY += .07 * .98;
        player.fallDistance = 0;
        if (!worldObj.isRemote && rideCooldown == 0 && player.isSneaking()) mountEntity(null);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("AttachFace", (byte) getAttachmentFacing().ordinal());
        tag.setInteger("SugarGliderCommand", getCommand());
        tag.setInteger("ForageCooldown", forageCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setAttachmentFacing(ForgeDirection.getOrientation(tag.getByte("AttachFace")));
        setCommand(tag.getInteger("SugarGliderCommand"));
        forageCooldown = tag.getInteger("ForageCooldown");
    }

    private static final class Forage {

        final int weight;
        final ItemStack stack;

        Forage(int weight, ItemStack stack) {
            this.weight = weight;
            this.stack = stack;
        }
    }

    /**
     * Alex's Mobs' glide: it walks to a wall at least three blocks high, climbs it, clings there for a while, then
     * leaps off and glides down to a block below, leaves when it would forage.
     */
    private static final class GlideGoal extends ModernGoal<EntitySugarGlider> {

        private boolean climbing, itsOver;
        private int climbTime, leapSearchCooldown, climbTimeout, airtime;
        private int[] climb, glide;
        private ForgeDirection climbOffset = ForgeDirection.UP;

        GlideGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.getForagingTime() > 0 || mob.isChild()
                || mob.orderedToSit()
                || mob.getRNG()
                    .nextInt(45) != 0)
                return false;
            ForgeDirection face = mob.getAttachmentFacing();
            if (face != ForgeDirection.DOWN) {
                climb = new int[] { MathHelper.floor_double(mob.posX) + face.offsetX,
                    MathHelper.floor_double(mob.posY) + face.offsetY,
                    MathHelper.floor_double(mob.posZ) + face.offsetZ };
                // Alex's Mobs keeps the last climb's side here; the side it clings to is the one to climb.
                climbOffset = face.getOpposite();
            } else climb = findClimbPos();
            return climb != null;
        }

        @Override
        public boolean canContinueToUse() {
            return climb != null && !itsOver
                && climbTimeout < 30
                && (!climbing || !mob.worldObj.isAirBlock(climb[0], climb[1], climb[2]))
                && mob.getForagingTime() <= 0
                && !mob.orderedToSit();
        }

        @Override
        public void start() {
            climbTimeout = leapSearchCooldown = airtime = climbTime = 0;
            climbing = true;
            navigation().stop();
        }

        @Override
        public void stop() {
            climbTimeout = 0;
            climb = glide = null;
            itsOver = false;
            mob.stopClimbing = false;
            mob.setGliding(false);
            navigation().stop();
        }

        @Override
        public void tick() {
            if (leapSearchCooldown > 0) leapSearchCooldown--;
            if (climbing) climb();
            else if (glide != null) glide();
        }

        private void climb() {
            ForgeDirection face = mob.getAttachmentFacing();
            double inDir = face == ForgeDirection.DOWN && mob.posY > climb[1] + .3 ? .5 + mob.width * .5 : .5;
            double ox = climb[0] + .5 + climbOffset.offsetX * inDir, oy = climb[1] + .5 + climbOffset.offsetY * inDir,
                oz = climb[2] + .5 + climbOffset.offsetZ * inDir;
            double dx = climb[0] + .5 - mob.posX, dz = climb[2] + .5 - mob.posZ;
            if (mob.posY > oy - .3 - mob.height) mob.stopClimbing = true;
            if (dx * dx + dz * dz < 3 && face != ForgeDirection.DOWN) {
                double length = Math.sqrt(dx * dx + dz * dz);
                if (length > 1E-4)
                    moveControl().launch(mob.motionX + dx / length * .1, mob.motionY, mob.motionZ + dz / length * .1);
            } else navigation().moveTo(ox, oy, oz, 1.0D);
            if (face == ForgeDirection.DOWN) {
                climbTimeout++;
                climbTime = 0;
                return;
            }
            climbTimeout = 0;
            if (++climbTime > 40 && leapSearchCooldown == 0) {
                int[] leapTo = findLeapPos(
                    mob.shouldForage() && mob.getRNG()
                        .nextInt(5) != 0);
                leapSearchCooldown = 5 + mob.getRNG()
                    .nextInt(10);
                if (leapTo != null) {
                    // Push off the trunk with the membrane closed. Only spread it
                    // after the body has cleared the supporting wall.
                    navigation().stop();
                    mob.stopClimbing = true;
                    mob.setAttachmentFacing(ForgeDirection.DOWN);
                    moveControl().launch(-face.offsetX * .38, .08, -face.offsetZ * .38);
                    glide = leapTo;
                    climbing = false;
                }
            }
        }

        private void glide() {
            if (!AirTravel.canFly(mob)) {
                mob.setGliding(false);
                mob.stopClimbing = false;
                itsOver = true;
                return;
            }
            mob.stopClimbing = false;
            mob.setGliding(true);
            double dx = glide[0] + .5 - mob.posX, dy = glide[1] + .5 - mob.posY, dz = glide[2] + .5 - mob.posZ,
                length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (airtime > 5 && (mob.isCollidedHorizontally || mob.onGround || length < 1.1)) {
                mob.setGliding(false);
                itsOver = true;
            }
            if (length > 1E-4) moveControl().launch(
                dx / length * .3,
                dy / length * .3,
                dz / length * .3,
                (float) Math.toDegrees(Math.atan2(dz, dx)) - 90);
            airtime++;
        }

        private Vec3 eye() {
            return Vec3.createVectorHelper(mob.posX, mob.posY + mob.getEyeHeight(), mob.posZ);
        }

        private MovingObjectPosition clip(int x, int y, int z) {
            MovingObjectPosition hit = mob.worldObj
                .func_147447_a(eye(), Vec3.createVectorHelper(x + .5, y + .5, z + .5), false, true, false);
            return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK ? hit : null;
        }

        private int[] findClimbPos() {
            int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
                z = MathHelper.floor_double(mob.posZ);
            for (int i = 0; i < 15; i++) {
                int tx = x + mob.getRNG()
                    .nextInt(16) - 8, ty = y + mob.getRNG()
                        .nextInt(4) + 1,
                    tz = z + mob.getRNG()
                        .nextInt(16) - 8;
                double dx = tx + .5 - mob.posX, dz = tz + .5 - mob.posZ;
                MovingObjectPosition hit = clip(tx, ty, tz);
                if (hit == null || dx * dx + dz * dz <= 4 || hit.sideHit < 2) continue;
                ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
                if (distanceOffGround(hit.blockX + side.offsetX, hit.blockY, hit.blockZ + side.offsetZ) > 3
                    && easilyClimbable(hit.blockX, hit.blockY, hit.blockZ)) {
                    climbOffset = side;
                    return new int[] { hit.blockX, hit.blockY, hit.blockZ };
                }
            }
            return null;
        }

        private int[] findLeapPos(boolean leavesOnly) {
            int x = MathHelper.floor_double(mob.posX) - climbOffset.offsetX,
                y = MathHelper.floor_double(mob.posY) - climbOffset.offsetY,
                z = MathHelper.floor_double(mob.posZ) - climbOffset.offsetZ;
            for (int i = 0; i < 15; i++) {
                MovingObjectPosition hit = clip(
                    x + mob.getRNG()
                        .nextInt(32) - 16,
                    y - 1
                        - mob.getRNG()
                            .nextInt(4),
                    z + mob.getRNG()
                        .nextInt(32) - 16);
                if (hit == null) continue;
                int hx = hit.blockX - x, hy = hit.blockY - y, hz = hit.blockZ - z;
                if (hx * hx + hy * hy + hz * hz > 4
                    && (!leavesOnly || mob.worldObj.getBlock(hit.blockX, hit.blockY, hit.blockZ)
                        .isLeaves(mob.worldObj, hit.blockX, hit.blockY, hit.blockZ)))
                    return new int[] { hit.blockX, hit.blockY, hit.blockZ };
            }
            return null;
        }

        private int distanceOffGround(int x, int y, int z) {
            int distance = 0;
            for (; y > 0 && mob.worldObj.isAirBlock(x, y, z); y--) distance++;
            return distance;
        }

        /** Whether solid blocks run all the way down from the spot to the glider's feet. */
        private boolean easilyClimbable(int x, int y, int z) {
            for (y--; y > mob.posY && !mob.worldObj.isAirBlock(x, y, z); y--);
            return y <= mob.posY;
        }
    }
}
