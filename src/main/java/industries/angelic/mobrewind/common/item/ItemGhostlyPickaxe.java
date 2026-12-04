/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import java.util.Iterator;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.world.BlockEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Alex's Mobs' ghostly pickaxe, an underminer's: iron-tier, it digs anything a pickaxe digs at 20 times hand speed.
 * When its holder's inventory is full, what it digs goes into the pickaxe, nine stacks of it, and comes back out as
 * room frees up. Ghast tears mend it; Alex's Mobs' repair item isn't in 1.7.10.
 */
public final class ItemGhostlyPickaxe extends ItemPickaxe {

    private static final int SLOTS = 9;

    public ItemGhostlyPickaxe() {
        super(ToolMaterial.IRON);
        setUnlocalizedName("ghostly_pickaxe");
        setTextureName("mobrewind:ghostly_pickaxe");
        setMaxDamage(700);
    }

    @Override
    public float getDigSpeed(ItemStack stack, Block block, int meta) {
        return block.isToolEffective("pickaxe", meta) || func_150897_b(block) ? 20 : 1;
    }

    @Override
    public boolean getIsRepairable(ItemStack tool, ItemStack material) {
        return material != null && material.getItem() == Items.ghast_tear;
    }

    private static ItemStack[] stored(ItemStack pickaxe) {
        ItemStack[] slots = new ItemStack[SLOTS];
        if (pickaxe.hasTagCompound() && pickaxe.getTagCompound()
            .hasKey("Items")) {
            NBTTagList list = pickaxe.getTagCompound()
                .getTagList("Items", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < list.tagCount() && i < SLOTS; i++)
                slots[i] = ItemStack.loadItemStackFromNBT(list.getCompoundTagAt(i));
        }
        return slots;
    }

    private static void store(ItemStack pickaxe, ItemStack[] slots) {
        NBTTagList list = new NBTTagList();
        for (ItemStack slot : slots)
            if (slot != null && slot.stackSize > 0) list.appendTag(slot.writeToNBT(new NBTTagCompound()));
        if (!pickaxe.hasTagCompound()) pickaxe.setTagCompound(new NBTTagCompound());
        pickaxe.getTagCompound()
            .setTag("Items", list);
    }

    /** Puts what fits into the pickaxe and returns what doesn't, or null. */
    private static ItemStack keep(ItemStack pickaxe, ItemStack item) {
        ItemStack[] slots = stored(pickaxe);
        item = item.copy();
        for (int i = 0; i < SLOTS && item.stackSize > 0; i++) {
            ItemStack slot = slots[i];
            if (slot == null) {
                slots[i] = item.copy();
                item.stackSize = 0;
            } else if (slot.isItemEqual(item) && ItemStack.areItemStackTagsEqual(slot, item)) {
                int moved = Math.min(item.stackSize, slot.getMaxStackSize() - slot.stackSize);
                slot.stackSize += moved;
                item.stackSize -= moved;
            }
        }
        store(pickaxe, slots);
        return item.stackSize > 0 ? item : null;
    }

    /** With a full inventory, a block dug with it drops into the pickaxe. */
    public static final class Drops {

        @SubscribeEvent
        public void harvest(BlockEvent.HarvestDropsEvent event) {
            EntityPlayer player = event.harvester;
            if (player == null || player.worldObj.isRemote) return;
            ItemStack held = player.getHeldItem();
            if (held == null || !(held.getItem() instanceof ItemGhostlyPickaxe)
                || player.inventory.getFirstEmptyStack() != -1) return;
            for (Iterator<ItemStack> it = event.drops.iterator(); it.hasNext();) {
                ItemStack drop = it.next();
                if (player.inventory.addItemStackToInventory(drop) && drop.stackSize <= 0) {
                    it.remove();
                    continue;
                }
                ItemStack left = keep(held, drop);
                if (left == null) it.remove();
                else drop.stackSize = left.stackSize;
            }
        }
    }

    /** Broken, it spills what it holds at its holder's feet. */
    public static final class Breaking {

        @SubscribeEvent
        public void broken(net.minecraftforge.event.entity.player.PlayerDestroyItemEvent event) {
            ItemStack stack = event.original;
            EntityPlayer player = event.entityPlayer;
            if (player.worldObj.isRemote || stack == null || !(stack.getItem() instanceof ItemGhostlyPickaxe)) return;
            for (ItemStack stored : stored(stack))
                if (stored != null) player.dropPlayerItemWithRandomChoice(stored, false);
        }
    }

    /** Every third tick in an inventory, it hands back a stored stack if there is room. */
    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held) {
        super.onUpdate(stack, world, entity, slot, held);
        if (world.isRemote || !(entity instanceof EntityPlayer) || entity.ticksExisted % 3 != 0) return;
        ItemStack[] slots = stored(stack);
        for (int i = 0; i < SLOTS; i++) {
            if (slots[i] == null) continue;
            if (((EntityPlayer) entity).inventory.addItemStackToInventory(slots[i])) {
                if (slots[i].stackSize <= 0) slots[i] = null;
                store(stack, slots);
                return;
            }
        }
    }

    /** Thrown out or broken, it spills what it holds. */
    @Override
    public boolean onEntityItemUpdate(EntityItem item) {
        ItemStack stack = item.getEntityItem();
        if (!item.worldObj.isRemote && stack.hasTagCompound()
            && stack.getTagCompound()
                .hasKey("Items")) {
            for (ItemStack stored : stored(stack)) if (stored != null) item.worldObj
                .spawnEntityInWorld(new EntityItem(item.worldObj, item.posX, item.posY, item.posZ, stored));
            stack.getTagCompound()
                .removeTag("Items");
        }
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        int shown = 0, total = 0;
        for (ItemStack stored : stored(stack)) {
            if (stored == null) continue;
            total++;
            if (shown++ < 5)
                tooltip.add(EnumChatFormatting.DARK_AQUA + stored.getDisplayName() + " x" + stored.stackSize);
        }
        if (total > 5) tooltip.add(
            EnumChatFormatting.DARK_AQUA + ""
                + EnumChatFormatting.ITALIC
                + net.minecraft.util.StatCollector
                    .translateToLocalFormatted("item.mobrewind.ghostly_pickaxe.more", total - 5));
    }
}
