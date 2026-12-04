/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.rainbow.Rainbows;

/**
 * Alex's Mobs' rainbow jelly, from comb jellies: eaten, or used on any creature, it leaves a rainbow shimmering over
 * it; renamed, a flag. It glints when renamed to one.
 */
public final class ItemRainbowJelly extends ItemFood {

    public ItemRainbowJelly() {
        super(1, .2F, false);
        setUnlocalizedName("rainbow_jelly");
        setTextureName("mobrewind:rainbow_jelly");
        setCreativeTab(CreativeTabs.tabFood);
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target) {
        int type = Rainbows.typeOf(stack);
        if (Rainbows.get(target) == type) return false;
        World world = player.worldObj;
        if (world.isRemote) {
            for (int j = 0; j < 6 + itemRand.nextInt(3); j++) world.spawnParticle(
                "slime",
                target.posX + (itemRand.nextFloat() - .5) * target.width,
                target.posY + target.height * .5 + itemRand.nextFloat() * target.height * .5,
                target.posZ + (itemRand.nextFloat() - .5) * target.width,
                0,
                0,
                0);
            return true;
        }
        Rainbows.set(target, type);
        target.playSound("mob.slime.small", 1, 1);
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) Rainbows.set(player, Rainbows.typeOf(stack));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack, int pass) {
        return Rainbows.typeOf(stack) > 1;
    }
}
