/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.core.motion.Move;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.Motor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.voidworm.VoidWormActionEvent.Kind;
import industries.angelic.mobrewind.api.voidworm.VoidWormRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Head-owned multipart lifecycle with native damage hooks and saved portal/death choreography. */
public final class EntityVoidWorm extends EntityMob
    implements IBossDisplayData, IVoidWormEntity, IModernKnockbackEntity {

    private static final NavProfile NAV = NavProfile.of(Free.flyer());

    /**
     * Alex's Mobs' void worm goals. Its flight keeps its target and portals each tick before them; it moves by the
     * motion its goals give it, and turns itself along its flight.
     */
    public static final Behavior<EntityVoidWorm> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityVoidWorm>goalSelector()
                .add(1, "enterPortal", p -> new FlightGoal(p, VoidWormFlight::inPortal, VoidWormFlight::enterPortal))
                .add(2, "attack", p -> new FlightGoal(p, VoidWormFlight::hasTarget, VoidWormFlight::attack))
                .add(3, "flyIdle", p -> new FlightGoal(p, flight -> true, VoidWormFlight::idle))
                .build(),
            ModernGoals.controls(EntityVoidWorm::isNoAI)))
        .sensor(agent -> agent.host().flight.upkeep())
        .motor((body, behavior) -> new Motor() {

            @Override
            public void commit(Move move) {}

            @Override
            public void rest() {}
        })
        .rotationOwnedByMob()
        .headAlongBody()
        .fullDetail()
        .build();

    /** One of its flight goals, running every tick, as its flight did, while its brain may act. */
    private static final class FlightGoal extends ModernGoal<EntityVoidWorm> {

        private final java.util.function.Predicate<VoidWormFlight> when;
        private final java.util.function.Consumer<VoidWormFlight> act;

        FlightGoal(String path, java.util.function.Predicate<VoidWormFlight> when,
            java.util.function.Consumer<VoidWormFlight> act) {
            super(path, NAV);
            this.when = when;
            this.act = act;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.flight.mayAct() && when.test(mob.flight);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (mob.flight.mayAct()) act.accept(mob.flight);
        }
    }

    private VoidWormChain chain;
    private final VoidWormFlight flight;
    private final EntityVoidWormPart[] projections = new EntityVoidWormPart[VoidWormChain.MAX_SEGMENTS];
    private UUID family, splitFrom;
    private boolean noAI, forcedInvulnerable, splitting;
    private int splitRetry;
    private VoidWormTransit transit;
    private boolean deathStarted, deathActing, deathLootIssued;
    private DamageSource deathSource;
    private int deathLooting, deathPlayerTime;
    private UUID deathPlayer;
    public float prevWormAngle, prevJawProgress, jawProgress;
    private float sampledWormAngle;
    private boolean hasSampledWormAngle;

    public EntityVoidWorm(World world) {
        super(world);
        setSize(3.4F, 3);
        isImmuneToFire = true;
        stepHeight = 2;
        chain = VoidWormChain.create(10, 3 + rand.nextInt(2));
        family = getUniqueID();
        flight = new VoidWormFlight(this);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, 0);
        dataWatcher.addObject(21, 0F);
        dataWatcher.addObject(22, 0);
        dataWatcher.addObject(23, (byte) 0);
        dataWatcher.addObject(24, 10);
        dataWatcher.addObject(25, 1F);
        dataWatcher.addObject(26, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(MobConfig.voidWormMaxHealth);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(256);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(5);
    }

    @Override
    public int getTotalArmorValue() {
        return 4;
    }

    public int getSegmentCount() {
        return worldObj.isRemote ? dataWatcher.getWatchableObjectInt(24) : chain.size();
    }

    public void setSegmentCount(int count) {
        if (chain != null) clearProjections();
        chain = VoidWormChain.create(count, 3 + rand.nextInt(2));
        dataWatcher.updateObject(24, chain.size());
    }

    public boolean isSplitter() {
        return dataWatcher.getWatchableObjectByte(23) != 0;
    }

    public void setSplitter(boolean value) {
        dataWatcher.updateObject(23, (byte) (value ? 1 : 0));
    }

    public float getWormSpeed() {
        return dataWatcher.getWatchableObjectFloat(25);
    }

    public void setWormSpeed(float speed) {
        dataWatcher.updateObject(25, VoidWormMath.clamp(speed, .4F, 1));
    }

    public float getWormAngle() {
        return dataWatcher.getWatchableObjectFloat(21);
    }

    public float getWormAngle(float partialTick) {
        float angle = getWormAngle();
        return hasSampledWormAngle ? prevWormAngle + (angle - prevWormAngle) * partialTick : angle;
    }

    public int getPortalTicks() {
        return dataWatcher.getWatchableObjectInt(22);
    }

    public boolean beginTransit(Vec3 destination) {
        if (worldObj.isRemote || !isEntityAlive() || transit != null) return false;
        transit = new VoidWormTransit(Vec3.createVectorHelper(posX, posY, posZ), destination);
        dataWatcher.updateObject(22, 10);
        timeUntilPortal = 300;
        flight.resetPortal();
        motionX = motionY = motionZ = 0;
        trace("TRANSIT", "to=" + destination);
        return true;
    }

    private void tickTransit() {
        if (transit == null) return;
        Vec3 v = transit.to;
        if (!VoidWormRegistry.loadedBounds(
            worldObj,
            net.minecraft.util.AxisAlignedBB
                .getBoundingBox(v.xCoord - 3, v.yCoord - 3, v.zCoord - 3, v.xCoord + 3, v.yCoord + 3, v.zCoord + 3)))
            return;
        boolean wasExited = transit.headExited();
        transit.advance();
        dataWatcher.updateObject(22, transit.headTicks());
        if (!wasExited && transit.headExited()) {
            setPosition(v.xCoord, v.yCoord, v.zCoord);
            prevPosX = lastTickPosX = posX;
            prevPosY = lastTickPosY = posY;
            prevPosZ = lastTickPosZ = posZ;
        }
    }

    public void openMouth(int ticks) {
        dataWatcher.updateObject(20, Math.max(0, Math.min(200, ticks)));
    }

    public boolean isMouthOpen() {
        return dataWatcher.getWatchableObjectInt(20) >= 5;
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean value) {
        noAI = value;
        if (value) {
            motionX = motionY = motionZ = 0;
            if (flight != null) flight.stop();
        }
    }

    @Override
    public boolean isEntityInvulnerable() {
        return forcedInvulnerable || super.isEntityInvulnerable();
    }

    public UUID getSplitFromUUID() {
        return splitFrom;
    }

    public boolean isRelated(EntityVoidWorm other) {
        return other != null && (other == this || family != null && family.equals(other.family));
    }

    boolean owns(VoidWormChain.Node node) {
        return chain != null && chain.contains(node);
    }

    void recordHealth(VoidWormChain.Node node, float health) {
        chain.setHealth(node, health);
    }

    void sever(VoidWormChain.Node node) {
        chain.sever(node);
    }

    public EntityVoidWormPart getSegment(int index) {
        return index >= 0 && index < getSegmentCount() ? projections[index] : null;
    }

    public void playPartHurt() {
        playSound(getHurtSound(), getSoundVolume(), getSoundPitch());
    }

    static boolean environmentalDamage(DamageSource d) {
        return d == null || d == DamageSource.fall
            || d == DamageSource.drown
            || d == DamageSource.inWall
            || d == DamageSource.outOfWorld
            || d == DamageSource.lava
            || d.isFireDamage();
    }

    @Override
    public boolean attackEntityFrom(DamageSource d, float amount) {
        return !deathStarted && !environmentalDamage(d) && super.attackEntityFrom(d, amount);
    }

    @Override
    public void onDeath(DamageSource source) {
        if (worldObj.isRemote || deathStarted || deathActing || isDead) return;
        deathActing = true;
        try {
            if (ForgeHooks.onLivingDeath(this, source)) {
                if (getHealth() <= 0 && !isDead) setHealth(1);
                return;
            }
            if (isDead || getHealth() > 0) return;
            deathStarted = dead = true;
            deathSource = source;
            deathPlayerTime = recentlyHit;
            deathPlayer = attackingPlayer == null ? null : attackingPlayer.getUniqueID();
            Entity killer = source.getEntity();
            deathLooting = killer instanceof EntityPlayer
                ? EnchantmentHelper.getLootingModifier((EntityLivingBase) killer)
                : 0;
            EntityLivingBase credited = func_94060_bK();
            if (scoreValue >= 0 && credited != null) credited.addToPlayerScore(this, scoreValue);
            if (killer != null) killer.onKillEntity(this);
            func_110142_aN().func_94549_h();
            transit = null;
            dataWatcher.updateObject(22, 0);
            flight.stop();
            motionX = motionZ = 0;
            motionY = .03;
            worldObj.setEntityState(this, (byte) 3);
        } finally {
            deathActing = false;
        }
    }

    @Override
    protected void onDeathUpdate() {
        if (!worldObj.isRemote && !deathStarted) onDeath(DamageSource.generic);
        if (!worldObj.isRemote && (!deathStarted || getHealth() > 0)) return;
        deathTime = Math.min(100, deathTime + 1);
        if (!worldObj.isRemote) {
            motionX = motionZ = 0;
            motionY = .03;
            tickSegments();
            if (deathTime >= (isSplitter() ? 20 : 80) && !deathLootIssued && !deathActing) {
                deathActing = true;
                try {
                    deathLootIssued = true;
                    java.util.ArrayList<EntityItem> drops = new java.util.ArrayList<>();
                    boolean loot = worldObj.getGameRules()
                        .getGameRuleBooleanValue("doMobLoot");
                    if (loot && !isSplitter()) {
                        drops.add(new EntityItem(worldObj, posX, posY, posZ, new ItemStack(ModItems.VOID_WORM_EYE)));
                        drops.add(
                            new EntityItem(worldObj, posX, posY, posZ, new ItemStack(ModItems.VOID_WORM_MANDIBLE, 2)));
                    }
                    captureDrops = true;
                    capturedDrops.clear();
                    try {
                        dropEquipment(deathPlayerTime > deathTime, deathLooting);
                        drops.addAll(capturedDrops);
                    } finally {
                        captureDrops = false;
                        capturedDrops.clear();
                    }
                    DamageSource source = deathSource == null ? DamageSource.generic : deathSource;
                    if (ForgeHooks.onLivingDrops(this, source, drops, deathLooting, deathPlayerTime > deathTime, 0))
                        drops.clear();
                    int xp = loot && deathPlayerTime > deathTime ? getExperiencePoints(attackingPlayer) : 0;
                    VoidWormLoot.queue(this, drops, xp);
                    worldObj.setEntityState(this, (byte) 60);
                    setDead();
                } finally {
                    deathActing = false;
                }
            }
        }
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        // Metadata arrives before the client tick. Preserve the previous tick's sample, not the new packet value.
        prevWormAngle = hasSampledWormAngle ? sampledWormAngle : getWormAngle();
        prevJawProgress = jawProgress;
        int jaw = dataWatcher.getWatchableObjectInt(20);
        jawProgress = Math.max(0, Math.min(5, jawProgress + (jaw > 0 ? 1 : -1)));
        if (!worldObj.isRemote && jaw > 0) dataWatcher.updateObject(20, jaw - 1);
        if (!worldObj.isRemote && isEntityAlive()) tickTransit();
        super.onLivingUpdate();
        if (!worldObj.isRemote && isEntityAlive()) {
            if (ticksExisted % 400 == 0) chain.regenerate();
            if (splitRetry > 0) splitRetry--;
            else processSplit();
            tickSegments();
            if (!noAI && getPortalTicks() <= 0) {
                if (transit != null) {
                    motionX *= .9;
                    motionY = motionY * .9 - .01;
                    motionZ *= .9;
                } else motionY += .01;
            }
            if (transit != null && transit.finished(chain.size())) transit = null;
        }
        fallDistance = 0;
        sampledWormAngle = getWormAngle();
        hasSampledWormAngle = true;
    }

    private void processSplit() {
        if (splitting || !isEntityAlive() || transit != null) return;
        VoidWormChain.Node cut = null;
        for (VoidWormChain.Node n : chain.nodes()) if (n.severed && n.health() <= 0) {
            cut = n;
            break;
        }
        if (cut == null) return;
        splitting = true;
        splitRetry = 20;
        try {
            VoidWormChain.Split plan = chain.planSplit(cut);
            if (!VoidWormRegistry.permit(Kind.SPLIT, this, projections[plan.index]) || !isEntityAlive()
                || !chain.isFresh(plan)) return;
            EntityVoidWorm child = null;
            if (plan.descendants.size() > 0) {
                child = new EntityVoidWorm(worldObj);
                child.chain = plan.descendants;
                child.dataWatcher.updateObject(24, child.chain.size());
                child.family = family;
                child.splitFrom = getUniqueID();
                child.setSplitter(true);
                child.setNoAI(noAI);
                child.forcedInvulnerable = isEntityInvulnerable();
                child.setWormSpeed(Math.max(.4F, getWormSpeed() * .8F));
                child.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                    .setBaseValue(
                        Math.max(1, getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue() * .5));
                child.setHealth(child.getMaxHealth());
                child.setLocationAndAngles(cut.x, cut.y, cut.z, cut.yaw, cut.pitch);
                child.dataWatcher.updateObject(21, cut.bank);
                child.prevWormAngle = child.sampledWormAngle = cut.bank;
                if (!worldObj.spawnEntityInWorld(child) || !child.isEntityAlive()
                    || !isEntityAlive()
                    || !chain.isFresh(plan)) {
                    child.setDead();
                    return;
                }
            }
            if (!chain.commit(plan)) {
                if (child != null) child.setDead();
                return;
            }
            if (projections[plan.index] != null) projections[plan.index].detachDeath();
            projections[plan.index] = null;
            for (int i = plan.index + 1; i < projections.length; i++) {
                EntityVoidWormPart part = projections[i];
                projections[i] = null;
                int next = i - plan.index - 1;
                if (part != null && child != null && next < child.chain.size()) {
                    child.projections[next] = part;
                    part.bind(child, child.chain.get(next), next);
                } else if (part != null) part.setDead();
            }
            dataWatcher.updateObject(24, chain.size());
            trace("SPLIT", "remaining=" + chain.size() + " child=" + (child == null ? 0 : child.getSegmentCount()));
        } finally {
            splitting = false;
        }
    }

    private void tickSegments() {
        double px = posX, py = posY, pz = posZ, oldX = prevPosX, oldY = prevPosY, oldZ = prevPosZ;
        float yaw = rotationYaw, oldBank = prevWormAngle;
        int spawnBudget = 8;
        int parentHurt = hurtTime, parentDeath = deathTime;
        for (int i = 0; i < chain.size(); i++) {
            VoidWormChain.Node n = chain.get(i);
            if (transit != null) {
                boolean parentExited = i == 0 ? transit.headExited() : transit.segmentExited(i - 1);
                if (parentExited != transit.segmentExited(i)) {
                    Vec3 anchor = transit.segmentExited(i) ? transit.to : transit.from;
                    px = oldX = anchor.xCoord;
                    py = oldY = anchor.yCoord;
                    pz = oldZ = anchor.zCoord;
                }
            }
            double nx = n.x, ny = n.y, nz = n.z;
            float bank = n.bank;
            // Fixed anatomical spacing: feeding each parent's speed back into the next link's length
            // amplifies compression/rebound down long chains, making the tail jump backwards.
            double r = VoidWormMath.spacing(i, n.scale(), n.tail());
            double tx = px + Math.sin(Math.toRadians(yaw)) * r, tz = pz - Math.cos(Math.toRadians(yaw)) * r;
            double ty = VoidWormMath.followY(py, oldY, n.scale());
            if (i > 0 && n.tail()
                && !chain.get(i - 1)
                    .tail())
                ty -= .3 * n.scale();
            if (!n.positioned) {
                nx = tx;
                ny = ty;
                nz = tz;
                n.yaw = yaw;
                n.pitch = rotationPitch;
                n.positioned = true;
            } else {
                n.yaw = VoidWormMath.flightYaw(n.yaw, oldX - nx, oldZ - nz, 12);
                n.pitch = VoidWormMath.flightPitch(n.pitch, oldX - nx, oldY - ny, oldZ - nz);
            }
            n.x = tx;
            n.y = ty;
            n.z = tz;
            n.bank = oldBank;
            if (transit != null) {
                int age = transit.segmentAge(i);
                n.portalTicks = transit.segmentTicks(i);
                if (age >= 0 && age < 10) {
                    Vec3 anchor = age >= 5 ? transit.to : transit.from;
                    n.x = tx = anchor.xCoord;
                    n.y = ty = anchor.yCoord;
                    n.z = tz = anchor.zCoord;
                    nx = tx;
                    ny = ty;
                    nz = tz;
                }
            } else if (n.portalTicks > 0) n.portalTicks--;
            EntityVoidWormPart part = projections[i];
            if (part != null && (!part.belongsTo(this, n) || worldObj.getEntityByID(part.getEntityId()) != part)) {
                part.setDead();
                projections[i] = part = null;
            }
            if (part == null && spawnBudget > 0
                && VoidWormRegistry
                    .loaded(worldObj, (int) Math.floor(tx), (int) Math.floor(ty), (int) Math.floor(tz))) {
                spawnBudget--;
                part = new EntityVoidWormPart(worldObj);
                part.bind(this, n, i);
                if (worldObj.spawnEntityInWorld(part) && isEntityAlive() && owns(n)) projections[i] = part;
                else {
                    part.setDead();
                    part = null;
                }
            }
            if (part != null) {
                part.project();
                part.parentVisual(parentHurt, parentDeath);
                parentHurt = part.hurtTime;
                parentDeath = part.deathTime;
            }
            px = tx;
            py = ty;
            pz = tz;
            oldX = nx;
            oldY = ny;
            oldZ = nz;
            yaw = n.yaw;
            oldBank = bank;
        }
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            MobLocomotion.updateHorizontalGait(this);
            return;
        }
        if (deathStarted) {
            motionX = motionZ = 0;
            motionY = .03;
            rotationPitch = VoidWormMath.turn(rotationPitch, 0, 5);
            if (VoidWormRegistry.loadedBounds(worldObj, boundingBox.addCoord(0, .03, 0))) moveEntity(0, .03, 0);
            MobLocomotion.updateHorizontalGait(this);
            return;
        }
        if (getPortalTicks() > 0 || !Double.isFinite(motionX + motionY + motionZ)) motionX = motionY = motionZ = 0;
        double length = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
        if (length > 2.4) {
            motionX *= 2.4 / length;
            motionY *= 2.4 / length;
            motionZ *= 2.4 / length;
        }
        float previousYaw = rotationYaw;
        rotationYaw = VoidWormMath.flightYaw(rotationYaw, motionX, motionZ, 12);
        dataWatcher.updateObject(21, VoidWormMath.bank(getWormAngle(), previousYaw, rotationYaw));
        if (VoidWormRegistry.loadedBounds(
            worldObj,
            boundingBox.addCoord(motionX, motionY, motionZ)
                .expand(1, 0, 1)))
            moveEntity(motionX, motionY, motionZ);
        else motionX = motionY = motionZ = 0;
        MobLocomotion.updateHorizontalGait(this);
        motionX *= .91;
        motionY *= .98;
        motionZ *= .91;
        rotationPitch = VoidWormMath.headPitch(rotationPitch, motionY);
        renderYawOffset = rotationYawHead = rotationYaw;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    protected void collideWithNearbyEntities() {}

    @Override
    public void handleHealthUpdate(byte event) {
        if (event == 60) {
            for (int i = 0; i < 20; i++) worldObj.spawnParticle(
                "explode",
                posX + (rand.nextDouble() - .5) * width * 2,
                posY + rand.nextDouble() * height,
                posZ + (rand.nextDouble() - .5) * width * 2,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02);
        } else super.handleHealthUpdate(event);
    }

    @Override
    public void applyEntityCollision(Entity other) {}

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean allowLeashing() {
        return true;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double delta, boolean ground) {
        fallDistance = 0;
    }

    @Override
    public void knockBack(Entity attacker, float amount, double x, double z) {
        ModernKnockback.apply(this, -x, -z, .4);
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        ModernKnockback.bonus(this, x, z);
    }

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return isSplitter() ? 8 : 50;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.void_worm.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.void_worm.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected float getSoundVolume() {
        return isWormSilent() ? 0 : 5;
    }

    public boolean isWormSilent() {
        return dataWatcher.getWatchableObjectByte(26) != 0;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setSegmentCount(25 + rand.nextInt(15));
        setHealth(getMaxHealth());
        return data;
    }

    public void prepareSummoned() {
        onSpawnWithEgg(null);
        for (int i = 0; i < chain.size(); i++) chain.get(i).portalTicks = i * 2;
        motionY = .2;
    }

    private void clearProjections() {
        for (int i = 0; i < projections.length; i++) {
            if (projections[i] != null) projections[i].setDead();
            projections[i] = null;
        }
    }

    @Override
    public void setDead() {
        if (projections != null && !worldObj.isRemote) clearProjections();
        super.setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setTag("WormChain", VoidWormChainIO.write(chain));
        n.setTag("Flight", flight.write());
        n.setBoolean("WormDeathStarted", deathStarted);
        n.setBoolean("WormLootIssued", deathLootIssued);
        n.setInteger("WormDeathLooting", deathLooting);
        n.setInteger("WormDeathPlayerTime", deathPlayerTime);
        if (deathPlayer != null) n.setString("WormDeathPlayer", deathPlayer.toString());
        if (transit != null) n.setTag("Transit", transit.write());
        n.setBoolean("NoAI", noAI);
        n.setBoolean("Silent", isWormSilent());
        n.setBoolean("WormInvulnerable", forcedInvulnerable);
        n.setBoolean("Splitter", isSplitter());
        n.setFloat("WormSpeed", getWormSpeed());
        n.setFloat("WormRoll", getWormAngle());
        n.setInteger("JawTicks", dataWatcher.getWatchableObjectInt(20));
        n.setString("WormFamily", family.toString());
        if (splitFrom != null) n.setString("SplitFrom", splitFrom.toString());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        clearProjections();
        chain = n.hasKey("WormChain", 10) ? VoidWormChainIO.read(n.getCompoundTag("WormChain"))
            : VoidWormChain.create(n.hasKey("SegmentCount", 99) ? n.getInteger("SegmentCount") : 10, 3);
        dataWatcher.updateObject(24, chain.size());
        noAI = n.getBoolean("NoAI");
        dataWatcher.updateObject(26, (byte) (n.getBoolean("Silent") ? 1 : 0));
        forcedInvulnerable = n.getBoolean("WormInvulnerable");
        setSplitter(n.getBoolean("Splitter"));
        setWormSpeed(n.hasKey("WormSpeed", 99) ? n.getFloat("WormSpeed") : 1);
        prevWormAngle = sampledWormAngle = VoidWormMath.finiteRoll(n.getFloat("WormRoll"));
        dataWatcher.updateObject(21, sampledWormAngle);
        openMouth(n.getInteger("JawTicks"));
        family = uuid(n.getString("WormFamily"));
        if (family == null) family = getUniqueID();
        splitFrom = uuid(n.getString("SplitFrom"));
        flight.read(n.getCompoundTag("Flight"));
        transit = VoidWormTransit.read(n.getCompoundTag("Transit"));
        dataWatcher.updateObject(22, transit == null ? 0 : transit.headTicks());
        deathStarted = dead = n.getBoolean("WormDeathStarted") && getHealth() <= 0;
        deathLootIssued = n.getBoolean("WormLootIssued");
        deathLooting = Math.max(0, Math.min(100, n.getInteger("WormDeathLooting")));
        deathPlayerTime = Math.max(0, Math.min(100, n.getInteger("WormDeathPlayerTime")));
        deathPlayer = uuid(n.getString("WormDeathPlayer"));
        if (deathPlayer != null) for (Object o : worldObj.playerEntities) if (((EntityPlayer) o).getUniqueID()
            .equals(deathPlayer)) attackingPlayer = (EntityPlayer) o;
    }

    static UUID uuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    void trace(String event, String detail) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("VoidWormTrace"))
            MobRewind.LOG.info("[VoidWormTrace] {} {} {}", getEntityId(), event, detail);
    }

    public String getAttackMode() {
        return flight.mode();
    }
}
