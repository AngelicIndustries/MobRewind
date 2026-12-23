/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import industries.angelic.mobrewind.common.entity.EntityVineLasso;

/** Alex's Mobs' vine lasso: swung like a bow is drawn, and thrown at a creature to lead it. */
public final class ItemVineLasso extends Item {

    public ItemVineLasso() {
        setUnlocalizedName("vine_lasso");
        setTextureName("mobrewind:vine_lasso");
        setMaxStackSize(1);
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
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {
        if (count % 7 == 0) player
            .playSound("mobrewind:item.vine_lasso.swing", 1, 1 + (itemRand.nextFloat() - itemRand.nextFloat()) * .2F);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int left) {
        if (world.isRemote || player.getHeldItem() != stack) return;
        EntityVineLasso lasso = new EntityVineLasso(world, player);
        lasso.setThrowableHeading(
            player.getLookVec().xCoord,
            player.getLookVec().yCoord,
            player.getLookVec().zCoord,
            power(getMaxItemUseDuration(stack) - left),
            1);
        world.spawnEntityInWorld(lasso);
        if (!player.capabilities.isCreativeMode)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    /** As a bow's draw: full after a second. */
    public static float power(int ticks) {
        float f = ticks / 20F;
        f = (f * f + f * 2) / 3;
        return Math.min(f, 1);
    }
}
