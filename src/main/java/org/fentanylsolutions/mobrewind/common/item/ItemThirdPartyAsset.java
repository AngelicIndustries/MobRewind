package org.fentanylsolutions.mobrewind.common.item;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;

import org.fentanylsolutions.mobrewind.thirdparty.ThirdPartyAssets;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ItemThirdPartyAsset extends Item {

    private final String asset;

    public ItemThirdPartyAsset(String name) {
        asset = name;
        setUnlocalizedName("thalassophobia_" + name);
        setCreativeTab(CreativeTabs.tabMaterials);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister icons) {
        itemIcon = ThirdPartyAssets.has("thalassophobia") ? icons.registerIcon("thalassophobia:" + asset)
            : Items.bone.getIconFromDamage(0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List items) {
        if (ThirdPartyAssets.has("thalassophobia")) super.getSubItems(item, tab, items);
    }
}
