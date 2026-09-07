package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.item.ItemRecord;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemDazeRecord extends ItemRecord {

    public ItemDazeRecord() {
        super("daze");
        setUnlocalizedName("music_disc_daze");
        setTextureName("mobrewind:music_disc_daze");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ResourceLocation getRecordResource(String name) {
        return new ResourceLocation("mobrewind:music_disc_daze");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getRecordNameLocal() {
        return "LudoCrypt - Daze";
    }
}
