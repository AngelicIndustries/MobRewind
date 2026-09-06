package org.fentanylsolutions.mobrewind.common.event;

import java.util.UUID;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class FrontierCapHandler {

    public static final UUID SPEED_ID = UUID.fromString("7e0292f2-9434-48d5-a29f-9583af7df28f");
    private static final AttributeModifier BONUS = new AttributeModifier(
        SPEED_ID,
        "Mob Rewind Frontier Cap",
        (double) .1F,
        0).setSaved(false);

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new FrontierCapHandler());
    }

    @SubscribeEvent
    public void living(LivingUpdateEvent event) {
        if (event.entityLiving instanceof EntityPlayer && !event.entityLiving.worldObj.isRemote)
            update((EntityPlayer) event.entityLiving);
    }

    public static void update(EntityPlayer player) {
        IAttributeInstance speed = player.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        ItemStack cap = player.getCurrentArmor(3);
        boolean active = player.isSneaking() && cap != null && cap.getItem() == ModItems.FRONTIER_CAP;
        if (active && speed.getModifier(SPEED_ID) == null) speed.applyModifier(BONUS);
        else if (!active && speed.getModifier(SPEED_ID) != null) speed.removeModifier(BONUS);
    }

    private FrontierCapHandler() {}
}
