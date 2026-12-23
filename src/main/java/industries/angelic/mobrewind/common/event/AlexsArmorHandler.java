/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.event;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.mobrewind.common.entity.Entities;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' rock shell chestplate, which rolls its sprinting wearer into a ball that bowls over what it hits; its
 * unsettling kimono, which most undead leave be and which reaches two blocks further; and its lava bottles, filled
 * from lava at the cost of a few seconds on fire.
 * <p>
 * The roll runs on both sides from what both know, the wearer's sprinting and sneaking, as players move themselves.
 */
public final class AlexsArmorHandler {

    public static final String ROLL_TICKS = "MobRewindRockyRoll", ROLL_STAMP = "MobRewindRockyRollStamp";
    /** The players whose reach the kimono now extends; not saved, as a new login gets a new reach. */
    private static final java.util.Set<EntityPlayer> EXTENDED = java.util.Collections
        .newSetFromMap(new java.util.WeakHashMap<>());
    public static final float KIMONO_REACH = 2;
    private static final int MAX_ROLL_TICKS = 30;

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new AlexsArmorHandler());
    }

    private AlexsArmorHandler() {}

    public static boolean isWearingRockyChestplate(EntityLivingBase entity) {
        ItemStack chest = entity.getEquipmentInSlot(3);
        return chest != null && chest.getItem() == ModItems.ROCKY_CHESTPLATE;
    }

    /** Rolled into a ball. */
    public static boolean isRockyRolling(EntityLivingBase entity) {
        return isWearingRockyChestplate(entity) && entity.getEntityData()
            .getInteger(ROLL_TICKS) > 0;
    }

    public static boolean isWearingKimono(EntityLivingBase entity) {
        if (entity == null) return false;
        ItemStack chest = entity.getEquipmentInSlot(3);
        return chest != null && chest.getItem() == ModItems.UNSETTLING_KIMONO;
    }

    /**
     * Undead that would take a kimono's wearer for their target leave it be, unless it hurt them; murmurs and the
     * wither take no notice of it.
     */
    @SubscribeEvent
    public void onSetTarget(net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent event) {
        if (event.entityLiving instanceof net.minecraft.entity.EntityLiving
            && calmedBy((net.minecraft.entity.EntityLiving) event.entityLiving, event.target))
            ((net.minecraft.entity.EntityLiving) event.entityLiving).setAttackTarget(null);
    }

    private static boolean calmedBy(net.minecraft.entity.EntityLiving mob, EntityLivingBase target) {
        return target != null && mob.getCreatureAttribute() == net.minecraft.entity.EnumCreatureAttribute.UNDEAD
            && !(mob instanceof industries.angelic.mobrewind.common.entity.EntityMurmur)
            && !(mob instanceof industries.angelic.mobrewind.common.entity.EntityMurmurHead)
            && !(mob instanceof net.minecraft.entity.boss.EntityWither)
            && isWearingKimono(target)
            && mob.getAITarget() != target;
    }

    /** The server's reach for a kimono's wearer, two blocks past Forge's five. */
    private static void kimonoReach(EntityPlayer player) {
        if (!(player instanceof net.minecraft.entity.player.EntityPlayerMP)) return;
        net.minecraft.server.management.ItemInWorldManager manager = ((net.minecraft.entity.player.EntityPlayerMP) player).theItemInWorldManager;
        boolean wearing = isWearingKimono(player), extended = EXTENDED.contains(player);
        if (wearing == extended) return;
        manager.setBlockReachDistance(manager.getBlockReachDistance() + (wearing ? KIMONO_REACH : -KIMONO_REACH));
        if (wearing) EXTENDED.add(player);
        else EXTENDED.remove(player);
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        EntityLivingBase roller = event.entityLiving;
        if (roller instanceof EntityPlayer && !roller.worldObj.isRemote) kimonoReach((EntityPlayer) roller);
        // A target put on its kimono after it was taken is let go too.
        if (!roller.worldObj.isRemote && roller instanceof net.minecraft.entity.EntityLiving
            && calmedBy(
                (net.minecraft.entity.EntityLiving) roller,
                ((net.minecraft.entity.EntityLiving) roller).getAttackTarget()))
            ((net.minecraft.entity.EntityLiving) roller).setAttackTarget(null);
        if (!isWearingRockyChestplate(roller)) {
            NBTTagCompound data = Entities.existingData(roller);
            if (data != null) data.removeTag(ROLL_TICKS);
            return;
        }
        roll(roller);
    }

    private static boolean flying(EntityLivingBase entity) {
        return entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying;
    }

    /** Alex's Mobs' {@code tickRockyRolling}: sprinting starts a roll of a second and a half; sneaking ends it. */
    static void roll(EntityLivingBase roller) {
        NBTTagCompound data = roller.getEntityData();
        int ticks = data.getInteger(ROLL_TICKS);
        boolean water = roller.isInWater();
        if (water) roller.motionY -= .015F;
        boolean again = roller.ticksExisted - data.getInteger(ROLL_STAMP) >= 20
            || Math.abs(roller.ticksExisted - data.getInteger(ROLL_STAMP)) > 100;
        if (ticks == 0) {
            if (roller.isSprinting() && !roller.isSneaking()
                && !flying(roller)
                && again
                && roller.ridingEntity == null) {
                data.setInteger(ROLL_TICKS, MAX_ROLL_TICKS);
                data.setInteger(ROLL_STAMP, roller.ticksExisted);
            }
            return;
        }
        if (!roller.worldObj.isRemote) for (Object o : roller.worldObj
            .getEntitiesWithinAABBExcludingEntity(roller, roller.boundingBox.expand(1, 1, 1))) {
                if (!(o instanceof EntityLivingBase) || o == roller.riddenByEntity || o == roller.ridingEntity)
                    continue;
                EntityLivingBase hit = (EntityLivingBase) o;
                if (hit.isOnSameTeam(roller)) continue;
                hit.attackEntityFrom(
                    roller instanceof EntityPlayer ? DamageSource.causePlayerDamage((EntityPlayer) roller)
                        : DamageSource.causeMobDamage(roller),
                    2 + roller.getRNG()
                        .nextFloat());
            }
        if (roller.fallDistance > 3) roller.fallDistance -= .5F;
        double mx = roller.onGround ? roller.motionX : roller.motionX * .9,
            mz = roller.onGround ? roller.motionZ : roller.motionZ * .9;
        float yaw = (float) Math.toRadians(roller.rotationYaw), push = water ? .05F : .15F;
        roller.motionX = mx - MathHelper.sin(yaw) * push;
        roller.motionZ = mz + MathHelper.cos(yaw) * push;
        roller.motionY = !water && !roller.isSneaking() ? ticks >= MAX_ROLL_TICKS ? .27 : roller.motionY : -.1F;
        if (ticks > 1 || !roller.isSprinting()) ticks--;
        if ((flying(roller) || roller.isSneaking()) && again) ticks = 0;
        data.setInteger(ROLL_TICKS, ticks);
    }

    /**
     * A glass bottle used on a lava source fills with lava and sets its filler alight for six seconds. A click with a
     * block behind the lava comes as a block click too, just before: filling at both would fill two.
     */
    @SubscribeEvent
    public void onInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR || !MobConfig.lavaBottleEnabled) return;
        EntityPlayer player = event.entityPlayer;
        if (player.worldObj.isRemote) return;
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null || held.getItem() != Items.glass_bottle) return;
        if (fillLavaBottle(player.worldObj, player)) {
            event.useItem = Event.Result.DENY;
            event.useBlock = Event.Result.DENY;
            event.setCanceled(true);
        }
    }

    /** Fills a held glass bottle from the lava source its holder looks at, if any. */
    public static boolean fillLavaBottle(World world, EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null || held.getItem() != Items.glass_bottle) return false;
        Vec3 eyes = Vec3.createVectorHelper(player.posX, player.boundingBox.minY + 1.62, player.posZ),
            look = player.getLookVec();
        double reach = 5;
        MovingObjectPosition hit = world.func_147447_a(
            eyes,
            eyes.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach),
            true,
            false,
            false);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return false;
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        if (world.getBlock(x, y, z)
            .getMaterial() != Material.lava || world.getBlockMetadata(x, y, z) != 0
            || !world.canMineBlock(player, x, y, z)) return false;
        world.playSoundAtEntity(player, "random.fizz", 1, 1);
        player.setFire(6);
        if (!player.capabilities.isCreativeMode) held.stackSize--;
        ItemStack bottle = new ItemStack(ModItems.LAVA_BOTTLE);
        if (!player.inventory.addItemStackToInventory(bottle)) player.dropPlayerItemWithRandomChoice(bottle, false);
        player.inventoryContainer.detectAndSendChanges();
        return true;
    }
}
