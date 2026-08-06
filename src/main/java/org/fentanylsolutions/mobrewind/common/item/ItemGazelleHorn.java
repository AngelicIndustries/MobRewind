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

public final class ItemGazelleHorn extends Item {

    public ItemGazelleHorn() {
        setUnlocalizedName("gazelle_horn");
        setTextureName(MobRewind.MODID + ":gazelle_horn");
        setCreativeTab(CreativeTabs.tabMaterials);
        // The brewing-stand mixin handles the exact recipe and NBT result. This fallback expression keeps the item a
        // valid automated ingredient without making unrelated ordinary potions brewable.
        setPotionEffect("&1&5+6");
    }

    @Override
    public boolean onEntityItemUpdate(EntityItem entityItem) {
        ((AccessorEntity) (Object) entityItem).mobrewind$setImmuneToFire(true);
        return false;
    }
}
