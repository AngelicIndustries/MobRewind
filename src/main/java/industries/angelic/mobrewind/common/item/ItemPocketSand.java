/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.google.common.collect.MapMaker;

import industries.angelic.mobrewind.api.guster.GusterRegistry;
import industries.angelic.mobrewind.common.entity.EntitySandShot;

/** Immediate projectile use; no bow animation or creative ammunition/durability cost. */
public final class ItemPocketSand extends Item {

    /** By identity, as a player who died comes back as another with the same id and its ticks at 0. */
    private static final Map<EntityPlayer, Integer> READY = new MapMaker().weakKeys()
        .makeMap();
    private static final Set<EntityPlayer> ACTIVE = Collections
        .newSetFromMap(new IdentityHashMap<EntityPlayer, Boolean>());

    public ItemPocketSand() {
        setUnlocalizedName("pocket_sand");
        setTextureName("mobrewind:pocket_sand");
        setCreativeTab(CreativeTabs.tabCombat);
        setMaxStackSize(1);
        setMaxDamage(220);
    }

    public static int ammunitionSlot(EntityPlayer player) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++)
            if (GusterRegistry.isSand(player.inventory.mainInventory[i])) return i;
        return -1;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        Integer ready = READY.get(player);
        if (world.isRemote || stack == null
            || stack.stackSize <= 0
            || player.getHeldItem() != stack
            || ready != null && player.ticksExisted < ready
            || !ACTIVE.add(player)) return stack;
        try {
            boolean creative = player.capabilities.isCreativeMode;
            int slot = ammunitionSlot(player);
            if (!creative && slot < 0) return stack;
            ItemStack ammo = slot < 0 ? null : player.inventory.mainInventory[slot];
            ItemStack original = ammo == null ? null : ammo.copy(), originalTool = stack.copy();
            EntitySandShot shot = new EntitySandShot(world, player, true);
            Vec3 look = player.getLookVec();
            shot.shoot(look.xCoord, look.yCoord, look.zCoord, 1.2F, 11);
            if (!world.spawnEntityInWorld(shot)) return stack;
            if (player.isDead || player.worldObj != world
                || player.getHeldItem() != stack
                || !ItemStack.areItemStacksEqual(stack, originalTool)
                || player.capabilities.isCreativeMode != creative
                || !creative && (player.inventory.mainInventory[slot] != ammo
                    || !ItemStack.areItemStacksEqual(ammo, original))) {
                shot.setDead();
                return stack;
            }
            READY.put(player, player.ticksExisted + 2);
            if (!creative) {
                if (--ammo.stackSize <= 0) player.inventory.mainInventory[slot] = null;
                stack.damageItem(1, player);
                player.inventory.markDirty();
            }
            world.playSoundAtEntity(player, "dig.sand", .5F, 1.2F + world.rand.nextFloat() * .4F);
            return stack;
        } finally {
            ACTIVE.remove(player);
        }
    }
}
