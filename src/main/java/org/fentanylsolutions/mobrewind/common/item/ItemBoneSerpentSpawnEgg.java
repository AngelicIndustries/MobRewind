package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.block.BlockLiquid;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A mod-local spawn egg that does not consume a global entity ID. */
public final class ItemBoneSerpentSpawnEgg extends Item {

    private static final int PRIMARY_COLOR = 0xE5D9C4;
    private static final int SECONDARY_COLOR = 0xFF6038;

    public ItemBoneSerpentSpawnEgg() {
        setUnlocalizedName("spawn_egg_bone_serpent");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    }

    @Override
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {}

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return Items.spawn_egg.getIconFromDamageForRenderPass(damage, pass);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 0 ? PRIMARY_COLOR : SECONDARY_COLOR;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;

        int spawnX = x;
        int spawnY = y;
        int spawnZ = z;
        switch (side) {
            case 0:
                --spawnY;
                break;
            case 1:
                ++spawnY;
                break;
            case 2:
                --spawnZ;
                break;
            case 3:
                ++spawnZ;
                break;
            case 4:
                --spawnX;
                break;
            case 5:
                ++spawnX;
                break;
            default:
                break;
        }

        spawnSerpent(stack, player, world, spawnX + 0.5D, spawnY, spawnZ + 0.5D);
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;

        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, true);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return stack;
        int x = hit.blockX;
        int y = hit.blockY;
        int z = hit.blockZ;
        if (!world.canMineBlock(player, x, y, z) || !player.canPlayerEdit(x, y, z, hit.sideHit, stack)) return stack;
        if (world.getBlock(x, y, z) instanceof BlockLiquid) {
            spawnSerpent(stack, player, world, x + 0.5D, y, z + 0.5D);
        }
        return stack;
    }

    private static void spawnSerpent(ItemStack stack, EntityPlayer player, World world, double x, double y, double z) {
        EntityBoneSerpent serpent = new EntityBoneSerpent(world);
        serpent.setLocationAndAngles(x, y, z, world.rand.nextFloat() * 360, 0);
        serpent.rotationYawHead = serpent.rotationYaw;
        serpent.renderYawOffset = serpent.rotationYaw;
        serpent.onSpawnWithEgg((IEntityLivingData) null);
        if (stack.hasDisplayName()) serpent.setCustomNameTag(stack.getDisplayName());
        if (world.spawnEntityInWorld(serpent) && !player.capabilities.isCreativeMode) --stack.stackSize;
    }
}
