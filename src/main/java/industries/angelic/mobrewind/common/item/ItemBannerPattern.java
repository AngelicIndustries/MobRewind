package industries.angelic.mobrewind.common.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * An Alex's Mobs banner pattern: with Et Futurum Requiem's banners, crafted with a banner (and a dye) it adds its
 * pattern, and stays in the grid as a loom keeps a pattern. {@code key} is Alex's Mobs' pattern name, e.g. "bear".
 */
public final class ItemBannerPattern extends Item {

    private final String key;

    public ItemBannerPattern(String key) {
        this.key = key;
        setMaxStackSize(1);
        setUnlocalizedName("banner_pattern_" + key);
        // Alex's Mobs uses Minecraft's generic pattern-paper icon, not its own artwork; 1.7.10's paper stands in.
        setTextureName("paper");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    }

    /** Alex's Mobs' pattern name, which with "mobrewind_" before it names the pattern and its mask. */
    public String key() {
        return key;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("item.banner_pattern_" + key + ".desc"));
    }

    @Override
    public boolean hasContainerItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getContainerItem(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.stackSize = 1;
        return copy;
    }

    @Override
    public boolean doesContainerItemLeaveCraftingGrid(ItemStack stack) {
        return false;
    }
}
