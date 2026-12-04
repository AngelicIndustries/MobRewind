package industries.angelic.mobrewind.common.item;

import net.minecraft.item.ItemRecord;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' Thime disc, which seals now and then bring up from the sea floor for fish. */
public final class ItemThimeRecord extends ItemRecord {

    public ItemThimeRecord() {
        super("thime");
        setUnlocalizedName("music_disc_thime");
        setTextureName("mobrewind:music_disc_thime");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ResourceLocation getRecordResource(String name) {
        return new ResourceLocation("mobrewind:music_disc_thime");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getRecordNameLocal() {
        return "LudoCrypt - Thime";
    }
}
