package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

/** Persistent, recoverable display skeleton. No AI or independent head/body rotation. */
public final class EntityColossoteusFossil extends EntityLiving implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation IDLE = RawAnimation.begin()
        .thenLoop("animation.colossoteus_fossil.idle");

    public EntityColossoteusFossil(World world) {
        super(world);
        setSize(4, 9);
        isImmuneToFire = true;
        ignoreFrustumCheck = true;
        func_110163_bv();
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(5);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "dig.stone";
    }

    @Override
    protected String getDeathSound() {
        return "dig.stone";
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        dropItem(ModItems.COLOSSOTEUS_FOSSIL, 1);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.isFireDamage() || source == DamageSource.fall
            || source == DamageSource.drown
            || source == DamageSource.cactus
            || source == DamageSource.wither) return false;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYawHead = rotationYaw;
        prevRenderYawOffset = prevRotationYawHead = prevRotationYaw;
        return 0;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        motionX = motionZ = 0;
        if (worldObj.isRemote) {
            motionY = 0;
            return;
        }
        motionY -= .08;
        moveEntity(0, motionY, 0);
        motionY *= .98;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers
            .add(new AnimationController<EntityColossoteusFossil>("display", 0, test -> test.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
