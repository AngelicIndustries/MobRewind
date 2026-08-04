package org.fentanylsolutions.mobrewind.common.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.registry.GameRegistry;

public final class BoneSerpentLoot {

    private static ItemStack boneBlock;

    public static void resolveBoneBlock() {
        List<ItemStack> entries = OreDictionary.getOres("blockBone");
        for (ItemStack entry : entries) {
            if (entry != null && entry.getItem() != null) {
                use(entry, "the registered blockBone Ore Dictionary entry");
                return;
            }
        }
        Block etFuturumBone = GameRegistry.findBlock("etfuturum", "bone");
        if (etFuturumBone != null) {
            use(new ItemStack(etFuturumBone), "GTNH Et Futurum's etfuturum:bone fallback");
            return;
        }
        MobRewind.LOG.info(
            "No blockBone Ore Dictionary entry or GTNH Et Futurum Bone Block is present; Bone Serpents will omit that drop pool");
    }

    private static void use(ItemStack entry, String source) {
        boneBlock = entry.copy();
        boneBlock.stackSize = 1;
        MobRewind.LOG.info("Bone Serpents will drop {} from {}", boneBlock.getDisplayName(), source);
    }

    public static ItemStack getBoneBlock() {
        return boneBlock == null ? null : boneBlock.copy();
    }

    private BoneSerpentLoot() {}
}
