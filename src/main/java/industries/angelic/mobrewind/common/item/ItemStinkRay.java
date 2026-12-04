/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.entity.EntityFart;

/**
 * Alex's Mobs' stink ray: drawn half a second or more and let go, it puffs a reeking cloud ahead; four to a stink
 * bottle, which using it empty loads, handing back the glass bottle.
 */
public final class ItemStinkRay extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon empty;

    public ItemStinkRay() {
        setUnlocalizedName("stink_ray");
        setTextureName("mobrewind:stink_ray");
        setMaxStackSize(1);
        setMaxDamage(5);
        setCreativeTab(CreativeTabs.tabCombat);
    }

    public static boolean isUsable(ItemStack stack) {
        return stack.getItemDamage() < stack.getMaxDamage() - 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        itemIcon = register.registerIcon(getIconString());
        empty = register.registerIcon(getIconString() + "_empty");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        return isUsable(stack) ? itemIcon : empty;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getIconIndex(stack);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.bow;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return isUsable(stack) ? 72000 : 0;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (isUsable(stack)) {
            player.setItemInUse(stack, getMaxItemUseDuration(stack));
            return stack;
        }
        boolean loaded = player.capabilities.isCreativeMode;
        if (!loaded && player.inventory.consumeInventoryItem(ModItems.STINK_BOTTLE)) {
            loaded = true;
            ItemStack bottle = new ItemStack(Items.glass_bottle);
            if (!player.inventory.addItemStackToInventory(bottle)) player.dropPlayerItemWithRandomChoice(bottle, false);
        }
        if (loaded) stack.setItemDamage(0);
        return stack;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int left) {
        int held = getMaxItemUseDuration(stack) - left;
        if (!isUsable(stack) || held < 10) return;
        world.playSoundAtEntity(
            player,
            "mobrewind:item.stink_ray.fire",
            1,
            .9F + (itemRand.nextFloat() - itemRand.nextFloat()) * .2F);
        if (world.isRemote) return;
        EntityFart fart = new EntityFart(world, player, true);
        float power = ItemVineLasso.power(held);
        net.minecraft.util.Vec3 look = player.getLookVec();
        fart.setThrowableHeading(look.xCoord, look.yCoord, look.zCoord, .2F + power * .4F, 10);
        world.spawnEntityInWorld(fart);
        stack.damageItem(1, player);
    }
}
