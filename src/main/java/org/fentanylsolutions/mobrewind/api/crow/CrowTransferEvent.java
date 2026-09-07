package org.fentanylsolutions.mobrewind.api.crow;

import net.minecraft.entity.Entity;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntityCrow;

import cpw.mods.fml.common.eventhandler.Cancelable;

/** Server-only preflight veto. The item and position are snapshots, not mutable transaction inputs. */
@Cancelable
public final class CrowTransferEvent extends LivingEvent {

    public enum Kind {
        PICKUP,
        EAT,
        DROP,
        DEPOSIT,
        CROP
    }

    public final Kind kind;
    public final Entity target;
    public final IInventory inventory;
    public final ChunkCoordinates position;
    public final ItemStack item;

    public CrowTransferEvent(EntityCrow crow, Kind kind, Entity target, IInventory inventory, ChunkCoordinates position,
        ItemStack item) {
        super(crow);
        this.kind = kind;
        this.target = target;
        this.inventory = inventory;
        this.position = position == null ? null : new ChunkCoordinates(position);
        this.item = item == null ? null : item.copy();
    }
}
