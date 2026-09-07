package org.fentanylsolutions.mobrewind.api.mungus;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntityMungus;

import cpw.mods.fml.common.eventhandler.Cancelable;

/** Before Mungus resource or world mutation. Forge block protection is additionally honored. */
@Cancelable
public final class MungusChangeEvent extends LivingEvent {

    public enum Kind {
        FEED,
        SHEAR,
        SPORE,
        GROW,
        BURST,
        REVERT
    }

    public final Kind kind;
    public final EntityPlayer player;
    public final ItemStack item;
    public final ChunkCoordinates position;

    public MungusChangeEvent(EntityMungus m, Kind kind, EntityPlayer player, ItemStack item,
        ChunkCoordinates position) {
        super(m);
        this.kind = kind;
        this.player = player;
        this.item = item == null ? null : item.copy();
        this.position = position == null ? null : new ChunkCoordinates(position);
    }
}
