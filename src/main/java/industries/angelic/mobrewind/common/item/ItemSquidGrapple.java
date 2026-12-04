/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.entity.EntitySquidGrapple;

/**
 * Alex's Mobs' grappling squok: drawn like a bow, it shoots a tentacle that sticks to a block and pulls its holder
 * there. Lost tentacles mend it.
 */
public final class ItemSquidGrapple extends Item {

    public ItemSquidGrapple() {
        setUnlocalizedName("squid_grapple");
        setTextureName("mobrewind:squid_grapple");
        setMaxStackSize(1);
        setMaxDamage(450);
        setCreativeTab(CreativeTabs.tabTools);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.bow;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        player.setItemInUse(stack, getMaxItemUseDuration(stack));
        return stack;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int left) {
        if (world.isRemote) return;
        world.playSoundAtEntity(
            player,
            "mobrewind:entity.giant_squid.tentacle",
            1,
            1 + (itemRand.nextFloat() - itemRand.nextFloat()) * .2F);
        EntitySquidGrapple hook = new EntitySquidGrapple(world, player, true);
        Vec3 look = player.getLookVec();
        hook.shoot(look.xCoord, look.yCoord, look.zCoord, power(getMaxItemUseDuration(stack) - left) * 3, 1);
        hook.rotationYaw = hook.prevRotationYaw = player.rotationYaw;
        hook.rotationPitch = hook.prevRotationPitch = player.rotationPitch;
        world.spawnEntityInWorld(hook);
        EntitySquidGrapple.fired(player, hook);
        stack.damageItem(1, player);
    }

    /** Alex's Mobs' draw curve, much as a bow's: full after a second. */
    public static float power(int ticks) {
        float f = ticks / 20F;
        f = (f * f + f + f * 2) / 4;
        return Math.min(f, 1);
    }

    @Override
    public boolean getIsRepairable(ItemStack stack, ItemStack material) {
        return material.getItem() == ModItems.LOST_TENTACLE;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal(getUnlocalizedName() + ".desc"));
    }
}
