/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.MobRewind;

public final class ItemBlockReptileEgg extends ItemBlock {

    @SideOnly(Side.CLIENT)
    private IIcon inventoryIcon;

    public ItemBlockReptileEgg(Block block) {
        super(block);
        setUnlocalizedName(
            block.getUnlocalizedName()
                .substring("tile.".length()));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getSpriteNumber() {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        inventoryIcon = register.registerIcon(MobRewind.MODID + ":" + getUnlocalizedName().substring("item.".length()));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return inventoryIcon;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.getBlock(x, y, z) == field_150939_a) {
            if (!player.canPlayerEdit(x, y, z, side, stack)) return false;
            int metadata = world.getBlockMetadata(x, y, z);
            int eggs = BlockReptileEgg.getEggCount(metadata);
            if (eggs < 4) {
                if (!world.isRemote) {
                    world.setBlockMetadataWithNotify(
                        x,
                        y,
                        z,
                        BlockReptileEgg.metadata(BlockReptileEgg.getHatch(metadata), eggs + 1),
                        3);
                    world.playSoundEffect(
                        x + 0.5D,
                        y + 0.5D,
                        z + 0.5D,
                        "dig.stone",
                        0.7F,
                        0.9F + world.rand.nextFloat() * 0.2F);
                    if (!player.capabilities.isCreativeMode) --stack.stackSize;
                }
                return true;
            }
        }
        return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
    }
}
