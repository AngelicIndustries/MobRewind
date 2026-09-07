package org.fentanylsolutions.mobrewind.api.snappingturtle;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle;

import cpw.mods.fml.common.eventhandler.Cancelable;

/** Before moss/tool mutation or protected payout. A denied payout retains its selected reward for retry. */
@Cancelable
public final class SnappingTurtleShearEvent extends LivingEvent {

    public final EntityPlayer player;
    public final ItemStack reward;
    public final int moss;

    public SnappingTurtleShearEvent(EntityAlligatorSnappingTurtle turtle, EntityPlayer player, ItemStack reward) {
        super(turtle);
        this.player = player;
        this.reward = reward.copy();
        moss = turtle.getMoss();
    }
}
