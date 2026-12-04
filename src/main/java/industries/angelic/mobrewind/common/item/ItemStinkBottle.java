/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.mobrewind.common.block.BlockSkunkSpray;

/** Alex's Mobs' stink bottle: skunk spray in a bottle, poured back onto a block face to leave the glass bottle. */
public final class ItemStinkBottle extends Item {

    public ItemStinkBottle() {
        setUnlocalizedName("stink_bottle");
        setTextureName("mobrewind:stink_bottle");
        setCreativeTab(CreativeTabs.tabMisc);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        ForgeDirection clicked = ForgeDirection.getOrientation(side);
        int tx = x + clicked.offsetX, ty = y + clicked.offsetY, tz = z + clicked.offsetZ;
        if (!player.canPlayerEdit(tx, ty, tz, side, stack)) return false;
        if (world.isRemote) return true;
        if (!BlockSkunkSpray.place(world, tx, ty, tz, clicked.getOpposite())) return false;
        world.playSoundEffect(tx + .5, ty + .5, tz + .5, "mobrewind:entity.skunk.spray", 1, 1);
        if (!player.capabilities.isCreativeMode) {
            --stack.stackSize;
            ItemStack bottle = new ItemStack(Items.glass_bottle);
            if (!player.inventory.addItemStackToInventory(bottle)) player.dropPlayerItemWithRandomChoice(bottle, false);
        }
        return true;
    }
}
