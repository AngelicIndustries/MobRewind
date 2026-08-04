/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntity;

public final class ItemBoneSerpentTooth extends Item {

    public ItemBoneSerpentTooth() {
        setUnlocalizedName("bone_serpent_tooth");
        setTextureName(MobRewind.MODID + ":bone_serpent_tooth");
        setCreativeTab(CreativeTabs.tabMaterials);
    }

    @Override
    public boolean onEntityItemUpdate(EntityItem entityItem) {
        ((AccessorEntity) (Object) entityItem).mobrewind$setImmuneToFire(true);
        return false;
    }
}
