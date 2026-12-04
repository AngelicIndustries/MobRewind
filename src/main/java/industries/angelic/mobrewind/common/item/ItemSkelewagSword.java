/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraftforge.common.util.EnumHelper;

/**
 * Alex's Mobs' skelewag sword, a skelewag's bill: as durable as iron, a little weaker than an iron sword, and mended
 * with bones. It blocks as any 1.7.10 sword does.
 */
public final class ItemSkelewagSword extends ItemSword {

    /** Iron's uses; a sword of it deals 3.5 more than a bare hand, as Alex's Mobs'. */
    private static final ToolMaterial SKELEWAG = EnumHelper.addToolMaterial("MOBREWIND_SKELEWAG", 2, 250, 6, -.5F, 14);

    public ItemSkelewagSword() {
        super(SKELEWAG);
        setUnlocalizedName("skelewag_sword");
        setTextureName("mobrewind:skelewag_sword");
    }

    @Override
    public boolean getIsRepairable(ItemStack tool, ItemStack material) {
        return material != null && material.getItem() == Items.bone;
    }
}
