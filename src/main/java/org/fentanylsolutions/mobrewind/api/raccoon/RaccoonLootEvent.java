package org.fentanylsolutions.mobrewind.api.raccoon;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon;

import cpw.mods.fml.common.eventhandler.Cancelable;

/** Server-only veto immediately before taking one inventory item or using one villager trade. */
@Cancelable
public final class RaccoonLootEvent extends LivingEvent {

    public final IInventory inventory;
    public final ChunkCoordinates position;
    public final EntityVillager villager;
    public final int slot;
    public final ItemStack item;

    public RaccoonLootEvent(EntityRaccoon raccoon, IInventory inventory, ChunkCoordinates position,
        EntityVillager villager, int slot, ItemStack item) {
        super(raccoon);
        this.inventory = inventory;
        this.position = position == null ? null : new ChunkCoordinates(position);
        this.villager = villager;
        this.slot = slot;
        this.item = item.copy();
    }
}
