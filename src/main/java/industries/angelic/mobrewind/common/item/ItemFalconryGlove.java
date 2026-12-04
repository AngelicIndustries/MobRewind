package industries.angelic.mobrewind.common.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import industries.angelic.mobrewind.common.entity.FalconryBird;

/** Native swing covers empty air, blocks and entity attacks; server resolves the perched bird and target. */
public final class ItemFalconryGlove extends Item {

    public ItemFalconryGlove() {
        setMaxStackSize(1);
        setUnlocalizedName("falconry_glove");
        setTextureName("mobrewind:falconry_glove");
    }

    public boolean onEntitySwing(EntityLivingBase e, ItemStack s) {
        if (!(e instanceof EntityPlayer)) return false;
        EntityPlayer p = (EntityPlayer) e;
        FalconryBird a = FalconryBird.perchedOn(p);
        if (a == null) return false;
        if (p.worldObj.isRemote) industries.angelic.mobrewind.common.network.MobRewindNetwork.requestEagleLaunch();
        else a.launch(p);
        return true;
    }

    public boolean onLeftClickEntity(ItemStack s, EntityPlayer p, Entity target) {
        return FalconryBird.perchedOn(p) != null;
    }
}
