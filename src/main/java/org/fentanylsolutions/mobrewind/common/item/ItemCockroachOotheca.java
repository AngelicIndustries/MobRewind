package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityCockroachEgg;

public final class ItemCockroachOotheca extends Item {

    public ItemCockroachOotheca() {
        setUnlocalizedName("cockroach_ootheca");
        setTextureName("mobrewind:cockroach_ootheca");
        setCreativeTab(CreativeTabs.tabMisc);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote && world.spawnEntityInWorld(new EntityCockroachEgg(world, player))) {
            world.playSoundAtEntity(player, "random.bow", .5F, .4F / (itemRand.nextFloat() * .4F + .8F));
            if (!player.capabilities.isCreativeMode) --stack.stackSize;
        }
        return stack;
    }
}
