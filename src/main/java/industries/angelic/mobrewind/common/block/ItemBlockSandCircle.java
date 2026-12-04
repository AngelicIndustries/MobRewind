/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlockWithMetadata;
import net.minecraft.item.ItemStack;

/** The sand circle's item: sand or red sand by metadata, named so. */
public final class ItemBlockSandCircle extends ItemBlockWithMetadata {

    public ItemBlockSandCircle(Block block) {
        super(block, block);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return (stack.getItemDamage() & 1) == 1 ? "tile.red_sand_circle" : super.getUnlocalizedName(stack);
    }
}
