/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.mobrewind.common.entity.EntityFlutter;

/** Alex's Mobs' potted flutter: a flutter carried in its flower pot, let out on a block. */
public final class ItemFlutterPot extends Item {

    public ItemFlutterPot() {
        setMaxStackSize(1);
        setUnlocalizedName("potted_flutter");
        setTextureName("mobrewind:potted_flutter");
        setCreativeTab(CreativeTabs.tabMisc);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        ForgeDirection face = ForgeDirection.getOrientation(side);
        int px = x + face.offsetX, py = y + face.offsetY, pz = z + face.offsetZ;
        if (!player.canPlayerEdit(px, py, pz, side, stack)) return false;
        EntityFlutter flutter = new EntityFlutter(world);
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey("FlutterData"))
            flutter.readEntityFromNBT(
                stack.getTagCompound()
                    .getCompoundTag("FlutterData"));
        else flutter.setPotted(true);
        if (stack.hasDisplayName()) flutter.setCustomNameTag(stack.getDisplayName());
        flutter.setLocationAndAngles(px + .5, py, pz + .5, world.rand.nextFloat() * 360, 0);
        if (!world.getCollidingBoundingBoxes(flutter, flutter.boundingBox)
            .isEmpty() || !world.spawnEntityInWorld(flutter)) return false;
        world.playSoundEffect(px + .5, py + .5, pz + .5, "dig.grass", 1, 1);
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }
}
