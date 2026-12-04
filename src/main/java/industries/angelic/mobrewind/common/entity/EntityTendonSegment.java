/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * Alex's Mobs' tendon whip tendon: it lashes out over three ticks from its holder, or from the tendon before it, to a
 * creature, strikes it, then leaps on to the nearest creature within eight blocks it can see that the chain hasn't
 * struck yet, a block weaker each time down to two. After four creatures, or with none left in reach, the chain draws
 * back from its tip. It is never saved.
 *
 * <p>
 * Alex's Mobs' first tendon leaps back onto its own creature, which its hurt immunity shrugs off, so the chain strikes
 * three; here each tendon remembers its own creature and the chain strikes four, the most Alex's Mobs means to.
 */
public final class EntityTendonSegment extends Entity {

    /** Ticks a tendon takes to reach out. */
    public static final float MAX_EXTEND_TIME = 3;
    private static final int MAX_TARGETS = 4;

    private static final int CREATOR = 16, FROM = 17, TO = 18, TARGETS = 19, FLAGS = 20;
    private static final int RETRACTING = 1, CLAW = 2, GLINT = 4;

    /** Each holder's newest tendon, apart for each side so the two threads never share a map. */
    private static final Map<EntityLivingBase, EntityTendonSegment> LAST_SERVER = new WeakHashMap<>(),
        LAST_CLIENT = new WeakHashMap<>();

    private final List<Entity> touched = new ArrayList<>();
    private boolean hasTouched, hasChained;
    private float damage = 5, progress;
    public float prevProgress;

    public EntityTendonSegment(World world) {
        super(world);
        setSize(.1F, .1F);
        ignoreFrustumCheck = true;
        isImmuneToFire = true;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(CREATOR, -1);
        dataWatcher.addObject(FROM, -1);
        dataWatcher.addObject(TO, -1);
        dataWatcher.addObject(TARGETS, 0);
        dataWatcher.addObject(FLAGS, (byte) CLAW);
    }

    /**
     * Lashes a first tendon from a holder at a creature, unless the holder's last tendon is still out within 30
     * blocks. Alex's Mobs' {@code launchTendonsAt}. Server side.
     */
    public static boolean launch(EntityLivingBase holder, Entity target, ItemStack whip) {
        if (!canLaunch(holder)) return false;
        EntityTendonSegment far = last(holder);
        if (far != null) far.setDead();
        LAST_SERVER.remove(holder);
        if (target == null) return false;
        EntityTendonSegment tendon = new EntityTendonSegment(holder.worldObj);
        tendon.setLocationAndAngles(holder.posX, holder.boundingBox.minY, holder.posZ, 0, 0);
        tendon.dataWatcher.updateObject(CREATOR, holder.getEntityId());
        tendon.dataWatcher.updateObject(FROM, holder.getEntityId());
        tendon.dataWatcher.updateObject(TO, target.getEntityId());
        tendon.flag(GLINT, whip != null && whip.isItemEnchanted());
        // The whip's own four damage; Alex's Mobs leaves a mob holding one at its default five.
        tendon.damage = holder instanceof EntityPlayer ? 4 : 5;
        tendon.touched.add(target);
        holder.worldObj.spawnEntityInWorld(tendon);
        LAST_SERVER.put(holder, tendon);
        return true;
    }

    /** Whether a holder has no tendon out within 30 blocks, so may lash another. */
    public static boolean canLaunch(EntityLivingBase holder) {
        EntityTendonSegment last = last(holder);
        return last == null || last.getDistanceToEntity(holder) > 30;
    }

    /** A holder's newest tendon still out, on either side. */
    public static EntityTendonSegment last(EntityLivingBase holder) {
        EntityTendonSegment last = (holder.worldObj.isRemote ? LAST_CLIENT : LAST_SERVER).get(holder);
        return last == null || last.isDead ? null : last;
    }

    private void flag(int flag, boolean on) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (on ? flags | flag : flags & ~flag));
    }

    private boolean flag(int flag) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & flag) != 0;
    }

    public boolean isRetracting() {
        return flag(RETRACTING);
    }

    public boolean hasClaw() {
        return flag(CLAW);
    }

    public boolean hasGlint() {
        return flag(GLINT);
    }

    public float getProgress() {
        return progress;
    }

    public int getTargetsHit() {
        return dataWatcher.getWatchableObjectInt(TARGETS);
    }

    private Entity entity(int index) {
        int id = dataWatcher.getWatchableObjectInt(index);
        return id == -1 ? null : worldObj.getEntityByID(id);
    }

    public Entity getCreator() {
        return entity(CREATOR);
    }

    /** Where it reaches from: its holder, or the tendon before it. */
    public Entity getFrom() {
        return entity(FROM);
    }

    public Entity getTo() {
        return entity(TO);
    }

    public boolean isCreator(Entity entity) {
        return dataWatcher.getWatchableObjectInt(CREATOR) == entity.getEntityId();
    }

    @Override
    public void onUpdate() {
        float progress = this.progress;
        prevProgress = progress;
        if (ticksExisted == 1 && !worldObj.isRemote)
            playSound("mobrewind:item.tendon_whip.whip", 1, .8F + rand.nextFloat() * .4F);
        super.onUpdate();
        Entity creator = getCreator(), current = getTo();
        if (worldObj.isRemote && creator instanceof EntityLivingBase) LAST_CLIENT.put((EntityLivingBase) creator, this);
        boolean retracting = isRetracting();
        if (progress < MAX_EXTEND_TIME && !retracting) this.progress = progress + 1;
        if (progress > 0 && retracting) this.progress = progress - 1;
        if (progress == 0 && retracting && !worldObj.isRemote) {
            Entity from = getFrom();
            if (from instanceof EntityTendonSegment) {
                ((EntityTendonSegment) from).flag(RETRACTING, true);
                setLast((EntityTendonSegment) from);
            } else setLast(null);
            setDead();
        }
        if (creator instanceof EntityLivingBase && current != null) {
            motionX = (current.posX - posX) * .5;
            motionY = (current.boundingBox.minY + current.height * .4 - posY) * .5;
            motionZ = (current.posZ - posZ) * .5;
            if (!worldObj.isRemote && !hasTouched && progress >= MAX_EXTEND_TIME) {
                hasTouched = true;
                strike((EntityLivingBase) creator, current);
            }
        }
        double mx = motionX, my = motionY, mz = motionZ;
        // Once it has struck, or has nothing left to strike, it leaps on or the chain draws back.
        if (!worldObj.isRemote && !hasChained
            && this.progress >= MAX_EXTEND_TIME
            && (hasTouched || current == null || !(creator instanceof EntityLivingBase))) {
            hasChained = true;
            Entity closest = null;
            if (creator instanceof EntityLivingBase && getTargetsHit() < MAX_TARGETS - 1)
                for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(8, 8, 8))) {
                    Entity entity = (Entity) o;
                    if (entity != creator && !touched.contains(entity)
                        && isValidTarget((EntityLivingBase) creator, entity)
                        && canSee(entity)
                        && (closest == null || getDistanceToEntity(entity) < getDistanceToEntity(closest)))
                        closest = entity;
                }
            if (closest != null) chainTo(closest);
            else flag(RETRACTING, true);
        }
        motionX *= .99;
        motionY *= .99;
        motionZ *= .99;
        setPosition(posX + mx, posY + my, posZ + mz);
    }

    private void strike(EntityLivingBase creator, Entity target) {
        if (target == creator) return;
        float dealt = damage;
        if (target instanceof EntityLivingBase) {
            ItemStack held = creator.getHeldItem();
            if (held != null && held.getItem() == ModItems.TENDON_WHIP)
                dealt += EnchantmentHelper.getEnchantmentModifierLiving(creator, (EntityLivingBase) target);
        }
        if (target.attackEntityFrom(new EntityDamageSourceIndirect("mob", this, creator).setProjectile(), dealt)
            && target instanceof EntityLivingBase) {
            EnchantmentHelper.func_151384_a((EntityLivingBase) target, creator);
            EnchantmentHelper.func_151385_b(creator, target);
        }
    }

    /**
     * Not on the holder's side, and a mob; or whatever the holder last struck or was last struck by.
     */
    private static boolean isValidTarget(EntityLivingBase creator, Entity entity) {
        if (!creator.isOnSameTeam((EntityLivingBase) entity) && !((EntityLivingBase) entity).isOnSameTeam(creator)
            && entity instanceof EntityLiving) return true;
        return entity == creator.getLastAttacker() || entity == creator.getAITarget();
    }

    private boolean canSee(Entity entity) {
        Vec3 from = Vec3.createVectorHelper(posX, posY + height * .85, posZ),
            to = Vec3.createVectorHelper(entity.posX, entity.boundingBox.minY + entity.getEyeHeight(), entity.posZ);
        return from.distanceTo(to) <= 128 && worldObj.func_147447_a(from, to, false, true, false) == null;
    }

    private void setLast(EntityTendonSegment tendon) {
        Entity creator = getCreator();
        if (!(creator instanceof EntityLivingBase)) return;
        if (tendon == null) LAST_SERVER.remove(creator);
        else LAST_SERVER.put((EntityLivingBase) creator, tendon);
    }

    private void chainTo(Entity target) {
        flag(CLAW, false);
        EntityTendonSegment child = new EntityTendonSegment(worldObj);
        child.touched.addAll(touched);
        child.touched.add(target);
        child.dataWatcher.updateObject(CREATOR, dataWatcher.getWatchableObjectInt(CREATOR));
        child.dataWatcher.updateObject(FROM, getEntityId());
        child.dataWatcher.updateObject(TO, target.getEntityId());
        child.dataWatcher.updateObject(TARGETS, getTargetsHit() + 1);
        child.setLocationAndAngles(target.posX, target.boundingBox.minY + target.height * .4, target.posZ, 0, 0);
        child.damage = Math.max(damage - 1, 2);
        child.flag(GLINT, hasGlint());
        setLast(child);
        worldObj.spawnEntityInWorld(child);
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double distanceSq) {
        return distanceSq < 64 * 64 * renderDistanceWeight * renderDistanceWeight;
    }
}
