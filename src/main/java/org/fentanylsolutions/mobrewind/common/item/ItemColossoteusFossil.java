package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.mobrewind.common.entity.EntityColossoteusFossil;
import org.fentanylsolutions.mobrewind.thirdparty.ThirdPartyAssets;

public final class ItemColossoteusFossil extends ItemThirdPartyAsset {

    public ItemColossoteusFossil() {
        super("colossoteus_fossil");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        if (!ThirdPartyAssets.has("thalassophobia") || !world.canMineBlock(player, x, y, z)
            || !player.canPlayerEdit(x, y, z, side, stack)) return false;
        ForgeDirection direction = ForgeDirection.getOrientation(side);
        int sx = x + direction.offsetX, sy = y + direction.offsetY, sz = z + direction.offsetZ;
        if (!player.canPlayerEdit(sx, sy, sz, side, stack)) return false;
        EntityColossoteusFossil fossil = new EntityColossoteusFossil(world);
        fossil.setLocationAndAngles(sx + .5, sy, sz + .5, Math.round(player.rotationYaw / 90) * 90, 0);
        if (!world.getCollidingBoundingBoxes(fossil, fossil.boundingBox)
            .isEmpty()) return false;
        fossil.renderYawOffset = fossil.rotationYawHead = fossil.rotationYaw;
        if (!world.isRemote) {
            if (!world.spawnEntityInWorld(fossil)) return false;
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }
}
