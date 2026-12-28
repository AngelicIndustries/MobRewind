/* Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.Arrays;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFleeLight;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.centipede.CentipedeRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;
import io.netty.buffer.ByteBuf;

/** One authoritative monster with transient vanilla multipart hitboxes, never separately saved children. */
public class EntityCaveCentipede extends EntityMob
    implements IEntityMultiPart, IEntityAdditionalSpawnData, IModernKnockbackEntity {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' centipede goals, its prey from the centipede registry. */
    public static final Behavior<EntityCaveCentipede> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityCaveCentipede>targetSelector()
                    .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .add(
                        2,
                        "players",
                        p -> new TargetGoals.NearestAttackable<>(
                            p,
                            NAV,
                            EntityPlayer.class,
                            20,
                            true,
                            true,
                            target -> true))
                    .add(
                        2,
                        "villagers",
                        p -> new TargetGoals.NearestAttackable<>(
                            p,
                            NAV,
                            EntityVillager.class,
                            20,
                            true,
                            true,
                            target -> true))
                    .add(
                        2,
                        "prey",
                        p -> new TargetGoals.NearestAttackable<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            45,
                            true,
                            true,
                            // Alex's Mobs' cockroach target, which nothing registered, and the registry's prey.
                            e -> e instanceof EntityCockroach || CentipedeRegistry.isPrey(e)))
                    .build(),
                ModernGoals.<EntityCaveCentipede>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "melee", p -> new MeleeAttackGoal<>(p, NAV, 1.4, false))
                    .add(2, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1, 13, false))
                    .add(3, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .add(4, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .add(5, "fleeLight", p -> new AnimalAIFleeLight<>(p, NAV, 1, 75, 5))
                    .build(),
                ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        // Its root model has no head of its own.
        .headAlongBody()
        .fullDetail()
        .build();

    @Override
    public void knockBack(Entity attacker, float damage, double dx, double dz) {
        ModernKnockback.apply(this, -dx, -dz, .4);
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        ModernKnockback.bonus(this, x, z);
    }

    @Override
    protected void setBeenAttacked() {
        velocityChanged = true;
    }

    public static final int MAX_SEGMENTS = 8;
    private static final int SEGMENTS = 20;
    private final EntityCaveCentipedePart[] parts = new EntityCaveCentipedePart[MAX_SEGMENTS];
    private final float[] yawHistory = new float[64];
    private int historyIndex = -1;

    public EntityCaveCentipede(World world) {
        super(world);
        setSize(.9F, .9F);
        stepHeight = 3;
        experienceValue = 13;
        ignoreFrustumCheck = true;
        for (int i = 0; i < parts.length; i++) parts[i] = new EntityCaveCentipedePart(this, i);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SEGMENTS, 5);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(35);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.22);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.5);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public int getTotalArmorValue() {
        return Math.min(20, 6 + super.getTotalArmorValue());
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    public boolean allowLeashing() {
        return true;
    }

    @Override
    public void setInPortal() {}

    @Override
    public int getVerticalFaceSpeed() {
        return 1;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source != DamageSource.inWall && super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean attackEntityAsMob(Entity entity) {
        if (worldObj.isRemote || !(entity instanceof EntityLivingBase)
            || getDistanceSqToEntity(entity) > attackReachSquared((EntityLivingBase) entity)
            || !getEntitySenses().canSee(entity)
            || !canEntityBeSeen(entity)) return false;
        EntityLivingBase target = (EntityLivingBase) entity;
        float before = target.getHealth() + target.getAbsorptionAmount();
        if (!super.attackEntityAsMob(entity) || before <= target.getHealth() + target.getAbsorptionAmount())
            return false;
        int seconds = worldObj.difficultySetting == EnumDifficulty.HARD ? 20
            : worldObj.difficultySetting == EnumDifficulty.NORMAL ? 10 : 3;
        target.addPotionEffect(new PotionEffect(Potion.poison.id, seconds * 20, 1));
        playSound("mobrewind:entity.cave_centipede.attack", getSoundVolume(), getSoundPitch());
        return true;
    }

    private double attackReachSquared(EntityLivingBase target) {
        return width * 2 * width * 2 + target.width;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setSegmentCount(5 + rand.nextInt(4));
        return super.onSpawnWithEgg(data);
    }

    public int getSegmentCount() {
        return MathHelper.clamp_int(dataWatcher.getWatchableObjectInt(SEGMENTS), 1, MAX_SEGMENTS);
    }

    public void setSegmentCount(int count) {
        dataWatcher.updateObject(SEGMENTS, MathHelper.clamp_int(count, 1, MAX_SEGMENTS));
    }

    public EntityCaveCentipedePart[] getSegments() {
        return parts;
    }

    @Override
    public Entity[] getParts() {
        return parts;
    }

    @Override
    public World func_82194_d() {
        return worldObj;
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float amount) {
        return part instanceof EntityCaveCentipedePart && ((EntityCaveCentipedePart) part).getParent() == this
            && ((EntityCaveCentipedePart) part).isActive()
            && attackEntityFrom(source, amount);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return MobConfig.enableCaveCentipedeSpawning && worldObj.difficultySetting != EnumDifficulty.PEACEFUL
            && posY <= MobConfig.caveCentipedeSpawnHeight
            && !worldObj.canBlockSeeTheSky(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ))
            && worldObj.getBlockLightValue(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ)) == 0
            && (MobConfig.caveCentipedeSpawnRolls <= 1 || rand.nextInt(MobConfig.caveCentipedeSpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        rotationYawHead = renderYawOffset = rotationYaw;
        updateSegments();
    }

    @Override
    protected float func_110146_f(float yaw, float distance) {
        // Root model has no articulated look yaw. Keep travel/body interpolation on the same branch.
        renderYawOffset = rotationYaw;
        return distance;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        motionX = motionY = motionZ = 0;
        prevLimbSwingAmount = limbSwingAmount;
        float moved = (float) Math.sqrt((posX - prevPosX) * (posX - prevPosX) + (posZ - prevPosZ) * (posZ - prevPosZ))
            * 4;
        limbSwingAmount += (Math.min(1, moved) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    public void updateSegments() {
        if (historyIndex < 0) {
            Arrays.fill(yawHistory, rotationYaw);
            historyIndex = 0;
        }
        // Source's retained gravity advances the ring even at rest. Clients have no physics integration;
        // use a shared world-tick cadence so their trailing turn does not freeze at low walking speed.
        historyIndex = (historyIndex + 1) & 63;
        yawHistory[historyIndex] = rotationYaw;
        Entity parent = this;
        for (int i = 0; i < parts.length; i++) {
            EntityCaveCentipedePart part = parts[i];
            part.prevPosX = part.lastTickPosX = part.posX;
            part.prevPosY = part.lastTickPosY = part.posY;
            part.prevPosZ = part.lastTickPosZ = part.posZ;
            part.prevRotationYaw = part.rotationYaw;
            part.prevRotationPitch = part.rotationPitch;
            if (!part.isActive()) {
                part.setPosition(posX, posY, posZ);
                continue;
            }
            float desired = yawHistory[(historyIndex - 4 - i * 4) & 63];
            double yaw = Math.toRadians(desired), spacing = i == 0 ? .925 : .975;
            double tx = parent.posX + Math.sin(yaw) * spacing, tz = parent.posZ - Math.cos(yaw) * spacing;
            double ty = part.findGroundHeight(tx, parent.posY, tz);
            boolean reset = part.ticksExisted == 0 || part.getDistanceSq(tx, ty, tz) > 64;
            part.placeCollisionSafe(tx, ty, tz, parent, reset);
            double dx = parent.posX - part.posX, dy = parent.posY - part.posY, dz = parent.posZ - part.posZ;
            if (dx * dx + dz * dz > 1E-8) part.rotationYaw = part.prevRotationYaw + MathHelper
                .wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(dz, dx)) - 90 - part.prevRotationYaw);
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            part.rotationPitch += MathHelper
                .clamp_float(MathHelper.wrapAngleTo180_float(pitch - part.rotationPitch), -10, 10);
            if (reset) {
                part.prevPosX = part.lastTickPosX = part.posX;
                part.prevPosY = part.lastTickPosY = part.posY;
                part.prevPosZ = part.lastTickPosZ = part.posZ;
                part.prevRotationYaw = part.rotationYaw;
                part.prevRotationPitch = part.rotationPitch;
            }
            part.ticksExisted++;
            parent = part;
        }
    }

    @Override
    public void applyEntityCollision(Entity other) {
        if (!(other instanceof EntityCaveCentipedePart)) super.applyEntityCollision(other);
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.cave_centipede.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {
        playSound("mobrewind:entity.cave_centipede.walk", 1, 1);
    }

    @Override
    protected void dropFewItems(boolean recent, int looting) {
        int n = rand.nextInt(3) + Math.round(rand.nextFloat() * Math.max(0, looting));
        if (n > 0) entityDropItem(new ItemStack(ModItems.CENTIPEDE_LEG, n), 0);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.CAVE_CENTIPEDE_SPAWN_EGG);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("SegCount", getSegmentCount());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setSegmentCount(tag.hasKey("SegCount") ? tag.getInteger("SegCount") : 5);
        historyIndex = -1;
    }

    @Override
    public void writeSpawnData(ByteBuf out) {
        if (parts[0].ticksExisted == 0) updateSegments();
        out.writeByte(getSegmentCount());
        out.writeByte(Math.max(0, historyIndex));
        for (float yaw : yawHistory) out.writeFloat(yaw);
        for (int i = 0; i < getSegmentCount(); i++) {
            EntityCaveCentipedePart p = parts[i];
            out.writeFloat((float) (p.posX - posX));
            out.writeFloat((float) (p.posY - posY));
            out.writeFloat((float) (p.posZ - posZ));
            out.writeFloat(p.rotationYaw);
            out.writeFloat(p.rotationPitch);
        }
    }

    @Override
    public void readSpawnData(ByteBuf in) {
        setSegmentCount(in.readUnsignedByte());
        historyIndex = in.readUnsignedByte() & 63;
        for (int i = 0; i < 64; i++) yawHistory[i] = in.readFloat();
        for (int i = 0; i < getSegmentCount(); i++) {
            EntityCaveCentipedePart p = parts[i];
            p.setPosition(posX + in.readFloat(), posY + in.readFloat(), posZ + in.readFloat());
            p.rotationYaw = p.prevRotationYaw = in.readFloat();
            p.rotationPitch = p.prevRotationPitch = in.readFloat();
            p.prevPosX = p.lastTickPosX = p.posX;
            p.prevPosY = p.lastTickPosY = p.posY;
            p.prevPosZ = p.lastTickPosZ = p.posZ;
            p.ticksExisted = 1;
        }
    }
}
