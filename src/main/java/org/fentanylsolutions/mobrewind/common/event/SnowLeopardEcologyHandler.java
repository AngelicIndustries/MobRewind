package org.fentanylsolutions.mobrewind.common.event;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntitySnowLeopard;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Correct source MOVE avoidance placement and install once per live Creeper. */
public final class SnowLeopardEcologyHandler {

    private final Set<EntityCreeper> installed = Collections.newSetFromMap(new WeakHashMap<EntityCreeper, Boolean>());

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new SnowLeopardEcologyHandler());
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (e.world.isRemote || !(e.entity instanceof EntityCreeper)) return;
        EntityCreeper creeper = (EntityCreeper) e.entity;
        if (installed.add(creeper))
            creeper.tasks.addTask(3, new EntityAIAvoidEntity(creeper, EntitySnowLeopard.class, 6, 1, 1.2));
    }
}
