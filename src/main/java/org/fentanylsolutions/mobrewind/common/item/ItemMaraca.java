package org.fentanylsolutions.mobrewind.common.item;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class ItemMaraca extends Item {

    private final Map<EntityPlayer, Long> lastUse = new WeakHashMap<>();

    public ItemMaraca() {
        setUnlocalizedName("maraca");
        setTextureName("mobrewind:maraca");
        setFull3D();
        setCreativeTab(CreativeTabs.tabMisc);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            long now = world.getTotalWorldTime();
            Long last = lastUse.get(player);
            if (last == null || now < last || now - last >= 3) {
                lastUse.put(player, now);
                world.playSoundAtEntity(player, "mobrewind:maraca", .5F, .8F + itemRand.nextFloat() * .4F);
            }
        }
        return stack;
    }
}
