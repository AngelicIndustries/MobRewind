/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHurtByTargetNotBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIPanicBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.MoveThroughVillageGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' rhinoceros: an armoured savanna giant that charges players who come within 3 blocks, and witches.
 * Given wheat it trusts that player, defends them and leaves them alone; it breeds on dead bushes and grass. Dipped
 * in a potion its horn carries the potion's first effect to what it gores, for 15 to 20 hits.
 */
public final class EntityRhinoceros extends EntityAnimal implements IAnimatedEntity {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' rhinoceros goals. */
    public static final Behavior<EntityRhinoceros> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityRhinoceros>targetSelector()
                    .add(1, "defendTrusted", p -> new DefendTrusted(p, NAV))
                    .add(
                        2,
                        "witches",
                        p -> ModernGoals.onlyWhen(
                            mob -> !mob.isChild(),
                            new TargetGoals.NearestAttackable<>(p, NAV, EntityWitch.class, 50, true, true, w -> true)))
                    .add(3, "nearPlayers", p -> new AttackNearPlayers(p, NAV))
                    .add(4, "hurtBy", p -> new AnimalAIHurtByTargetNotBaby<>(p, NAV, false))
                    .build(),
                ModernGoals.<EntityRhinoceros>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "melee", p -> new Gore(p, NAV))
                    .add(2, "panicBaby", p -> new AnimalAIPanicBaby<>(p, NAV, 1.25D))
                    .add(3, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(4, "tempt", p -> new TemptGoal<>(p, NAV, 1.0D, EntityRhinoceros::tempting, false))
                    .add(5, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                    .add(6, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 90, 1.0D, 18, 7))
                    .add(
                        7,
                        "strollVillage",
                        p -> ModernGoals
                            .onlyWhile(EntityRhinoceros::trustsAny, new MoveThroughVillageGoal<>(p, NAV, 1.0D, true)))
                    .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 15.0F))
                    .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_FLICK_EARS = Animation.create(20);
    public static final Animation ANIMATION_EAT_GRASS = Animation.create(35);
    public static final Animation ANIMATION_FLING = Animation.create(15);
    public static final Animation ANIMATION_SLASH = Animation.create(30);
    private static final Animation[] ANIMATIONS = { ANIMATION_FLICK_EARS, ANIMATION_EAT_GRASS, ANIMATION_FLING,
        ANIMATION_SLASH };
    private static final int ANGRY = 20, POTION = 21;

    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private final UUID[] trusted = new UUID[2];
    private int potionLevel, potionDuration, inflictedCount;

    public EntityRhinoceros(World world) {
        super(world);
        setSize(2.3F, 2.4F);
        stepHeight = 1.1F;
    }

    /** What it trusts a player for: wheat. */
    public static boolean pacifying(ItemStack stack) {
        return stack != null && stack.getItem() == Items.wheat;
    }

    /** What it breeds on: dead bushes and grass. */
    public static boolean breedingFood(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        return item == Item.getItemFromBlock(Blocks.deadbush) || item == Item.getItemFromBlock(Blocks.tallgrass);
    }

    public static boolean tempting(ItemStack stack) {
        return pacifying(stack) || breedingFood(stack);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(ANGRY, (byte) 0);
        dataWatcher.addObject(POTION, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(60);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.9);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(8);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** Alex's Mobs gives it 12 armour; its 4 toughness has no 1.7.10 equivalent. */
    @Override
    public int getTotalArmorValue() {
        return Math.min(20, super.getTotalArmorValue() + 12);
    }

    public boolean isAngry() {
        return dataWatcher.getWatchableObjectByte(ANGRY) != 0;
    }

    private void setAngry(boolean angry) {
        dataWatcher.updateObject(ANGRY, (byte) (angry ? 1 : 0));
    }

    /** The potion on its horn, or null. */
    public Potion getHornPotion() {
        int id = dataWatcher.getWatchableObjectInt(POTION);
        return id > 0 && id < Potion.potionTypes.length ? Potion.potionTypes[id] : null;
    }

    private void setHornPotion(int id, int level, int duration) {
        dataWatcher.updateObject(POTION, id);
        potionLevel = level;
        potionDuration = duration;
        inflictedCount = 0;
    }

    public boolean trusts(UUID uuid) {
        return uuid != null && (uuid.equals(trusted[0]) || uuid.equals(trusted[1]));
    }

    public boolean trustsAny() {
        return trusted[0] != null || trusted[1] != null;
    }

    private void addTrusted(UUID uuid) {
        if (trusted[0] != null) trusted[1] = uuid;
        else trusted[0] = uuid;
    }

    @Override
    public boolean isOnSameTeam(EntityLivingBase other) {
        if (other instanceof EntityTameable) {
            String owner = ((EntityTameable) other).func_152113_b();
            if (owner != null && !owner.isEmpty()) {
                try {
                    if (trusts(UUID.fromString(owner))) return true;
                } catch (IllegalArgumentException ignored) {}
            }
        }
        return super.isOnSameTeam(other) || trusts(other.getUniqueID());
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return breedingFood(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityRhinoceros(worldObj);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (super.interact(player)) return true;
        ItemStack stack = player.getCurrentEquippedItem();
        if (stack == null) return false;
        if (!isChild() && stack.getItem() == Items.potionitem) {
            List<?> effects = Items.potionitem.getEffects(stack);
            boolean empty = effects == null || effects.isEmpty();
            // Only water washes the horn. Ignore the splash bit when identifying the base potion.
            if (empty && (stack.getItemDamage() & ~0x4000) != 0) return false;
            if (!worldObj.isRemote) {
                if (empty) setHornPotion(0, 0, 0);
                else {
                    PotionEffect first = (PotionEffect) effects.get(0);
                    setHornPotion(first.getPotionID(), first.getAmplifier(), first.getDuration());
                }
                playSound("random.drink", 1, getSoundPitch());
                if (!player.capabilities.isCreativeMode) {
                    if (--stack.stackSize <= 0)
                        player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                    if (!player.inventory.addItemStackToInventory(new ItemStack(Items.glass_bottle)))
                        player.dropPlayerItemWithRandomChoice(new ItemStack(Items.glass_bottle), false);
                }
            }
            return true;
        }
        if (pacifying(stack) && !trusts(player.getUniqueID())) {
            if (!worldObj.isRemote) {
                addTrusted(player.getUniqueID());
                EntityLivingBase target = getAttackTarget();
                if (target != null && isOnSameTeam(target)) setAttackTarget(null);
                if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                playSound("eating", 1, getSoundPitch());
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean attackEntityAsMob(net.minecraft.entity.Entity target) {
        if (animation != NO_ANIMATION) return false;
        startAnimation(rand.nextBoolean() ? ANIMATION_SLASH : ANIMATION_FLING);
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        AnimationHandler.INSTANCE.updateAnimations(this);
        if (worldObj.isRemote) return;
        EntityLivingBase target = getAttackTarget();
        boolean fighting = target != null && target.isEntityAlive();
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY) - 1,
            z = MathHelper.floor_double(posZ);
        if (animation == NO_ANIMATION && !fighting) {
            if (motionX * motionX + motionY * motionY + motionZ * motionZ < .03 && rand.nextInt(500) == 0
                && worldObj.getBlock(x, y, z) == Blocks.grass) startAnimation(ANIMATION_EAT_GRASS);
            else if (rand.nextInt(200) == 0) startAnimation(ANIMATION_FLICK_EARS);
        }
        if (animation == ANIMATION_EAT_GRASS && animationTick == 30 && worldObj.getBlock(x, y, z) == Blocks.grass) {
            worldObj.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(Blocks.grass));
            if (Entities.mayGrief(this)) worldObj.setBlock(x, y, z, Blocks.dirt, 0, 2);
            heal(10);
        }
        if (!fighting) {
            setAngry(false);
            return;
        }
        float distance = getDistanceToEntity(target);
        setAngry(distance < 20);
        if (distance >= width + 3) return;
        if (animation == NO_ANIMATION) startAnimation(rand.nextBoolean() ? ANIMATION_SLASH : ANIMATION_FLING);
        if (distance >= width + 1.5F || !canEntityBeSeen(target)) return;
        float damage = target instanceof EntityWitch ? 10
            : (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
        float angle;
        if (animation == ANIMATION_FLING && animationTick >= 5 && animationTick <= 8) angle = 0;
        else if (animation == ANIMATION_SLASH
            && (animationTick >= 9 && animationTick <= 11 || animationTick >= 19 && animationTick <= 21))
            angle = animationTick <= 15 ? -90 : 90;
        else return;
        attackWithPotion(target, damage);
        launch(target, angle, 1);
        for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(1, 1, 1))) {
            EntityLivingBase other = (EntityLivingBase) o;
            if (other instanceof EntityAnimal || other == target || trusts(other.getUniqueID())) continue;
            attackWithPotion(other, Math.max(damage - 5, 1));
            launch(other, angle, .5F);
        }
    }

    /** Hurts it, and gives it the horn's potion unless it has that effect already. */
    private void attackWithPotion(EntityLivingBase target, float damage) {
        target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        Potion potion = getHornPotion();
        if (potion != null && !target.isPotionActive(potion)) {
            PotionEffect effect = new PotionEffect(potion.id, potionDuration, potionLevel);
            if (target.isPotionApplicable(effect)) {
                target.addPotionEffect(effect);
                inflictedCount++;
            }
        }
        if (inflictedCount > 15 && rand.nextInt(3) == 0 || inflictedCount > 20) setHornPotion(0, 0, 0);
    }

    /** Tosses it up and away, to the side by {@code angle} degrees. */
    private void launch(EntityLivingBase target, float angle, float scale) {
        float huge = 1 + rand.nextFloat() * .5F * scale;
        double strength = huge * (1 - target.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
            .getAttributeValue());
        ModernKnockback.toss(this, target, angle, strength, huge * .3F);
        target.onGround = false;
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        if (isChild()) super.func_145780_a(x, y, z, block);
        else playSound("mobrewind:elephant_walk", .2F, 1.2F);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.rhinoceros.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.rhinoceros.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return (MobConfig.rhinocerosSpawnRolls <= 1 || rand.nextInt(MobConfig.rhinocerosSpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        NBTTagList list = new NBTTagList();
        for (UUID uuid : trusted) if (uuid != null) list.appendTag(new NBTTagString(uuid.toString()));
        tag.setTag("Trusted", list);
        tag.setInteger("Potion", dataWatcher.getWatchableObjectInt(POTION));
        tag.setInteger("PotionLevel", potionLevel);
        tag.setInteger("PotionDuration", potionDuration);
        tag.setInteger("InflictedCount", inflictedCount);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        NBTTagList list = tag.getTagList("Trusted", 8);
        trusted[0] = trusted[1] = null;
        for (int i = 0; i < list.tagCount() && i < 2; i++) {
            try {
                addTrusted(UUID.fromString(list.getStringTagAt(i)));
            } catch (IllegalArgumentException ignored) {}
        }
        setHornPotion(tag.getInteger("Potion"), tag.getInteger("PotionLevel"), tag.getInteger("PotionDuration"));
        inflictedCount = tag.getInteger("InflictedCount");
    }

    private void startAnimation(Animation next) {
        AnimationHandler.INSTANCE.sendAnimationMessage(this, next);
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation animation) {
        this.animation = animation;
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
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    /**
     * Alex's Mobs' {@code MeleeAttackGoal(1.4, true)}, plus the turn toward its target its entity tick made: once in
     * reach it turns its body to face what it gores.
     */
    static final class Gore extends MeleeAttackGoal<EntityRhinoceros> {

        Gore(String path, NavProfile nav) {
            super(path, nav, 1.4D, true);
        }

        @Override
        public void tick() {
            super.tick();
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null || !mob.getEntitySenses()
                .canSee(target) || mob.getDistanceToEntity(target) >= mob.width + 1.5F) return;
            moveControl().face(
                (float) Math.toDegrees(Math.atan2(target.posZ - mob.posZ, target.posX - mob.posX)) - 90,
                mob.rotationPitch);
        }
    }

    /** Players within 3 blocks, now and then, unless it is a calf, in love or trusts anyone. */
    static final class AttackNearPlayers extends TargetGoals.NearestAttackable<EntityRhinoceros, EntityPlayer> {

        AttackNearPlayers(String path, NavProfile nav) {
            super(path, nav, EntityPlayer.class, 80, true, true, player -> true);
        }

        @Override
        public boolean canUse() {
            return !mob.isChild() && !mob.isInLove() && !mob.trustsAny() && super.canUse();
        }

        @Override
        protected double getFollowDistance() {
            return 3;
        }
    }

    /** What last hurt a trusted player, or what a trusted player last hurt, unless it trusts that too. */
    static final class DefendTrusted extends TargetGoals.Target<EntityRhinoceros> {

        private EntityLivingBase found;
        private EntityPlayer trusted;
        private boolean defending;
        private int timestamp;

        DefendTrusted(String path, NavProfile nav) {
            super(path, nav, false);
        }

        @Override
        public boolean canUse() {
            if (random().nextInt(reducedTickDelay(10)) != 0 || mob.isChild()) return false;
            for (UUID uuid : mob.trusted) {
                EntityPlayer player = uuid == null ? null : mob.worldObj.func_152378_a(uuid);
                if (player == null) continue;
                trusted = player;
                EntityLivingBase hurtBy = player.getAITarget(), hurt = player.getLastAttacker();
                if (player.func_142015_aE() != timestamp && valid(hurtBy)) {
                    found = hurtBy;
                    defending = true;
                    return true;
                }
                if (player.getLastAttackerTime() != timestamp && valid(hurt)) {
                    found = hurt;
                    defending = false;
                    return true;
                }
            }
            return false;
        }

        private boolean valid(EntityLivingBase target) {
            return target != null && !mob.trusts(target.getUniqueID())
                && mob.getDistanceSqToEntity(target) <= getFollowDistance() * getFollowDistance()
                && canAttack(target);
        }

        @Override
        public void start() {
            mob.setAttackTarget(found);
            timestamp = defending ? trusted.func_142015_aE() : trusted.getLastAttackerTime();
            super.start();
        }
    }
}
