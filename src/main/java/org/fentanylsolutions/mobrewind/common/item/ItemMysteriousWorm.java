/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityVoidWorm;
import org.fentanylsolutions.mobrewind.config.MobConfig;

/** The offered dropped stack remains authoritative until the new boss really joins. One accepted boss costs one. */
public final class ItemMysteriousWorm extends Item {

    private static final Set<EntityItem> SUMMONING = Collections
        .newSetFromMap(new IdentityHashMap<EntityItem, Boolean>());
    private static final String RETRY = "MobRewindWormSummonRetry";

    public ItemMysteriousWorm() {
        setUnlocalizedName("mysterious_worm");
        setTextureName("mobrewind:mysterious_worm");
        setCreativeTab(CreativeTabs.tabMisc);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.rare;
    }

    private boolean dimension(World w) {
        for (String id : MobConfig.voidWormSpawnDimensions) if (Integer.toString(w.provider.dimensionId)
            .equals(id)) return true;
        return false;
    }

    @Override
    public boolean onEntityItemUpdate(EntityItem item) {
        if (!MobConfig.voidWormSummonable || !dimension(item.worldObj) || item.posY >= -60 || item.isDead) return false;
        // This hook precedes native EntityItem's void-kill. A denied, unloaded or reentrant summon must not lose
        // payment.
        if (item.worldObj.isRemote || !SUMMONING.add(item)) return true;
        try {
            int retry = item.getEntityData()
                .getInteger(RETRY);
            if (retry > 0) {
                item.getEntityData()
                    .setInteger(RETRY, Math.min(20, retry) - 1);
                return true;
            }
            item.getEntityData()
                .setInteger(RETRY, 20);
            ItemStack stack = item.getEntityItem(), copy = stack == null ? null : stack.copy();
            if (copy == null || copy.stackSize <= 0 || copy.getItem() != this) return true;
            World world = item.worldObj;
            double x = item.posX, y = item.posY, z = item.posZ;
            if (!VoidWormRegistry.loadedBounds(world, AxisAlignedBB.getBoundingBox(x - 3, 0, z - 3, x + 3, 4, z + 3))
                || !VoidWormRegistry.permit(
                    Kind.SUMMON,
                    world,
                    item,
                    null,
                    MathHelper.floor_double(x),
                    0,
                    MathHelper.floor_double(z),
                    copy)
                || !fresh(item, world, stack, copy, x, y, z)) return true;
            EntityVoidWorm worm = new EntityVoidWorm(world);
            worm.setLocationAndAngles(x, 0, z, 0, -90);
            worm.prepareSummoned();
            if (!world.spawnEntityInWorld(worm) || !worm.isEntityAlive()
                || worm.worldObj != world
                || world.getEntityByID(worm.getEntityId()) != worm
                || !fresh(item, world, stack, copy, x, y, z)) {
                worm.setDead();
                return true;
            }
            if (copy.stackSize == 1) item.setDead();
            else {
                copy.stackSize--;
                item.setEntityItemStack(copy);
            }
            return true;
        } finally {
            SUMMONING.remove(item);
        }
    }

    private boolean fresh(EntityItem item, World w, ItemStack s, ItemStack copy, double x, double y, double z) {
        return !item.isDead && item.worldObj == w
            && w.getEntityByID(item.getEntityId()) == item
            && item.getEntityItem() == s
            && ItemStack.areItemStacksEqual(s, copy)
            && item.posX == x
            && item.posY == y
            && item.posZ == z
            && MobConfig.voidWormSummonable
            && dimension(w);
    }
}
