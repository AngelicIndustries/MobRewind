package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;

import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntity;

public final class ItemStraddlite extends Item {

    public ItemStraddlite() {
        setUnlocalizedName("straddlite");
        setTextureName("mobrewind:straddlite");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMaterials);
    }

    @Override
    public boolean onEntityItemUpdate(EntityItem item) {
        ((AccessorEntity) (Object) item).mobrewind$setImmuneToFire(true);
        return false;
    }
}
