package industries.angelic.mobrewind.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.mobrewind.common.block.BlockBananaPeel;
import industries.angelic.mobrewind.common.entity.DismountPosition;
import industries.angelic.mobrewind.common.entity.EntityBoneSerpent;
import industries.angelic.mobrewind.common.event.CrocodileChestplateHandler;

@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBase {

    @Inject(method = "dismountEntity", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$dismount(Entity mount, CallbackInfo callback) {
        if (!(mount instanceof DismountPosition)) return;
        EntityLivingBase rider = (EntityLivingBase) (Object) this;
        Vec3 at = ((DismountPosition) mount).dismountPosition(rider);
        if (at == null) return;
        rider.setPositionAndUpdate(at.xCoord, at.yCoord, at.zCoord);
        callback.cancel();
    }

    @WrapOperation(
        method = "attackEntityFrom",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/EntityLivingBase;limbSwingAmount:F",
            opcode = org.objectweb.asm.Opcodes.PUTFIELD),
        require = 1)
    private void mobrewind$damageDoesNotDriveGait(EntityLivingBase entity, float amount, Operation<Void> original) {
        original.call(
            entity,
            industries.angelic.mobrewind.common.entity.MobLocomotion
                .damageLimbAmount(entity.getClass(), entity.limbSwingAmount, amount));
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(
        method = "damageEntity",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityLivingBase;setAbsorptionAmount(F)V",
            ordinal = 0),
        argsOnly = true,
        ordinal = 0,
        require = 1)
    private float mobrewind$emuFinalDamage(float damage, net.minecraft.util.DamageSource source, float original) {
        return industries.angelic.mobrewind.common.event.EmuDefense
            .finalDamage((EntityLivingBase) (Object) this, source, damage);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(
        method = "onDeath",
        at = @At("STORE"),
        ordinal = 0,
        require = 1)
    private int mobrewind$snowLeopardLooting(int original, net.minecraft.util.DamageSource source) {
        return source.getEntity() instanceof industries.angelic.mobrewind.common.entity.EntitySnowLeopard ? original + 2
            : original;
    }

    @org.spongepowered.asm.mixin.injection.Redirect(
        method = "damageEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;setHealth(F)V"),
        require = 1)
    private void mobrewind$soulstealAcceptedDamage(EntityLivingBase victim, float health,
        net.minecraft.util.DamageSource source, float amount) {
        float before = victim.getHealth();
        victim.setHealth(health);
        industries.angelic.mobrewind.common.effect.PotionSoulsteal
            .afterDamage(victim, source, before - victim.getHealth());
    }

    @Inject(method = "moveEntityWithHeading", at = @At("TAIL"), require = 1)
    private void mobrewind$modernGait(float strafe, float forward, CallbackInfo callback) {
        if (this instanceof industries.angelic.mobrewind.common.entity.ModernGait)
            industries.angelic.mobrewind.common.entity.MobLocomotion.redoGait(
                (EntityLivingBase) (Object) this,
                (industries.angelic.mobrewind.common.entity.ModernGait) this);
    }

    @Inject(method = "onLivingUpdate", at = @At("HEAD"), require = 1)
    private void mobrewind$centipedeClimbing(CallbackInfo callback) {
        industries.angelic.mobrewind.common.event.CentipedeEquipmentHandler.tick((EntityLivingBase) (Object) this);
    }

    @Inject(method = "updatePotionEffects", at = @At("HEAD"), require = 1)
    private void mobrewind$poisonResistanceBeforeIterator(CallbackInfo callback) {
        industries.angelic.mobrewind.common.effect.ModEffects.clearResistedPoison((EntityLivingBase) (Object) this);
    }

    // Alfheim replaces the two field reads with a virtual getter before Mixin runs.
    // Either layout (or a mixture) must still provide both friction sampling sites.
    @Group(name = "mobrewind$bananaFriction", min = 2)
    @WrapOperation(
        method = "moveEntityWithHeading",
        at = @At(value = "FIELD", target = "Lnet/minecraft/block/Block;slipperiness:F"),
        require = 0,
        expect = 0)
    private float mobrewind$bananaPeelFootFriction(Block sampled, Operation<Float> original) {
        return original.call(BlockBananaPeel.frictionSample((EntityLivingBase) (Object) this, sampled));
    }

    @Group(name = "mobrewind$bananaFriction", min = 2)
    @WrapOperation(
        method = "moveEntityWithHeading",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/Block;getRelativeSlipperiness(Lnet/minecraft/entity/Entity;)F",
            remap = false),
        require = 0,
        expect = 0)
    private float mobrewind$bananaPeelRelativeFriction(Block sampled, Entity entity, Operation<Float> original) {
        // Do not read peel.slipperiness directly: Alfheim's snow armor can override it for this entity.
        return original.call(BlockBananaPeel.frictionSample(entity, sampled), entity);
    }

    @ModifyConstant(method = "onLivingUpdate", constant = @Constant(doubleValue = 0.005D), require = 3)
    private double mobrewind$endergradeModernMotionThreshold(double legacy) {
        // Its source acceleration is .005 and retained horizontal motion .00455. The legacy .005
        // cutoff erases it every tick, preventing acceleration; modern LivingEntity uses .003.
        return (Object) this instanceof industries.angelic.mobrewind.common.entity.EntityEndergrade ? .003D : legacy;
    }

    @Inject(method = "applyArmorCalculations", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$turtleMobArmor(net.minecraft.util.DamageSource source, float damage,
        org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> ci) {
        EntityLivingBase e = (EntityLivingBase) (Object) this;
        if (!(e instanceof net.minecraft.entity.player.EntityPlayer) && !source.isUnblockable()
            && industries.angelic.mobrewind.common.event.SpikedTurtleShellHandler.usesModernArmor(e))
            ci.setReturnValue(industries.angelic.mobrewind.common.event.SpikedTurtleShellHandler.mobArmor(e, damage));
    }

    @Inject(method = "knockBack", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$useBoneSerpentAttackKnockback(Entity attacker, float damage, double deltaX, double deltaZ,
        CallbackInfo callback) {
        if (attacker instanceof industries.angelic.mobrewind.common.entity.EntityKangaroo
            && ((industries.angelic.mobrewind.common.entity.EntityKangaroo) attacker)
                .deferStrikeKnockback((EntityLivingBase) (Object) this, deltaX, deltaZ)) {
            callback.cancel();
            return;
        }
        if (industries.angelic.mobrewind.common.event.SpikedTurtleShellHandler
            .knockback((EntityLivingBase) (Object) this, deltaX, deltaZ)) {
            callback.cancel();
            return;
        }
        if (!(attacker instanceof EntityBoneSerpent)) return;
        ((EntityBoneSerpent) attacker).mobrewind$applyAttackKnockback((EntityLivingBase) (Object) this, deltaX, deltaZ);
        callback.cancel();
    }

    @ModifyArg(
        method = "moveEntityWithHeading",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;moveFlying(FFF)V", ordinal = 0),
        index = 2,
        require = 1)
    private float mobrewind$applyCrocodileChestplateSwimSpeed(float acceleration) {
        return CrocodileChestplateHandler.adjustWaterAcceleration((EntityLivingBase) (Object) this, acceleration);
    }

}
