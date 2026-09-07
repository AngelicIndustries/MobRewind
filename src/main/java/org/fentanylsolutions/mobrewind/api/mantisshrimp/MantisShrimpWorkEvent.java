package org.fentanylsolutions.mobrewind.api.mantisshrimp;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;

import org.fentanylsolutions.mobrewind.common.entity.EntityMantisShrimp;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Cancel before a job or equipment payout commits; no client-side events. */
@Cancelable
public final class MantisShrimpWorkEvent extends Event {

    public enum Kind {
        MINE,
        HEAT,
        COOK,
        RETURN_ITEM,
        TAME
    }

    public final EntityMantisShrimp shrimp;
    public final Kind kind;
    public final ChunkCoordinates position;
    public final ItemStack item;

    public MantisShrimpWorkEvent(EntityMantisShrimp shrimp, Kind kind, ChunkCoordinates p, ItemStack item) {
        this.shrimp = shrimp;
        this.kind = kind;
        position = p == null ? null : new ChunkCoordinates(p);
        this.item = item == null ? null : item.copy();
    }
}
