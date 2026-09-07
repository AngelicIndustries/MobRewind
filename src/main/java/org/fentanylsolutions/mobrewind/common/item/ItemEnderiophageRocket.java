package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophageRocket;

public final class ItemEnderiophageRocket extends Item {

    private boolean using;

    public ItemEnderiophageRocket() {
        setUnlocalizedName("enderiophage_rocket");
        setTextureName("mobrewind:enderiophage_rocket");
        setCreativeTab(CreativeTabs.tabMisc);
    }

    @Override
    public boolean onItemUse(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int side, float hx, float hy,
        float hz) {
        if (side < 0 || side > 5 || !p.canPlayerEdit(x, y, z, side, s)) return false;
        if (w.isRemote) return true;
        ForgeDirection dir = ForgeDirection.getOrientation(side);
        return launch(
            s,
            p,
            w,
            new EntityEnderiophageRocket(
                w,
                x + hx + dir.offsetX * .15,
                y + hy + dir.offsetY * .15,
                z + hz + dir.offsetZ * .15),
            false);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (!w.isRemote && EnderiophageRegistry.gliding(p)) launch(s, p, w, new EntityEnderiophageRocket(w, p), true);
        return p.getHeldItem();
    }

    private boolean launch(ItemStack s, EntityPlayer p, World w, EntityEnderiophageRocket rocket, boolean boost) {
        if (using || s == null || s.stackSize < 1 || p.getHeldItem() != s) return false;
        using = true;
        try {
            ItemStack copy = s.copy();
            int slot = p.inventory.currentItem;
            boolean creative = p.capabilities.isCreativeMode;
            if (!EnderiophageRegistry.permit(
                Kind.ROCKET,
                w,
                p,
                rocket,
                MathHelper.floor_double(rocket.posX),
                MathHelper.floor_double(rocket.posY),
                MathHelper.floor_double(rocket.posZ),
                s) || !fresh(p, w, s, copy, slot, creative) || boost && !EnderiophageRegistry.gliding(p)) return false;
            if (!w.spawnEntityInWorld(rocket)) {
                rocket.setDead();
                return false;
            }
            if (!fresh(p, w, s, copy, slot, creative) || boost && !EnderiophageRegistry.gliding(p)) {
                rocket.setDead();
                return false;
            }
            if (!creative) {
                s.stackSize--;
                p.inventory.markDirty();
            }
            return true;
        } finally {
            using = false;
        }
    }

    private boolean fresh(EntityPlayer p, World w, ItemStack s, ItemStack copy, int slot, boolean creative) {
        return p.isEntityAlive() && p.worldObj == w
            && p.getHeldItem() == s
            && p.inventory.currentItem == slot
            && ItemStack.areItemStacksEqual(copy, s)
            && p.capabilities.isCreativeMode == creative;
    }
}
