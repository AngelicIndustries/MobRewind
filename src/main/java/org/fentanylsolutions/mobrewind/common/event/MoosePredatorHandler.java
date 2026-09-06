package org.fentanylsolutions.mobrewind.common.event;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.entity.ai.EntityAITargetNonTamed;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntityMoose;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Source wolf finalize-spawn hook, installed once per live entity (also works after NBT reload). */
public final class MoosePredatorHandler {

    private final Set<EntityWolf> installed = Collections.newSetFromMap(new WeakHashMap<EntityWolf, Boolean>());

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new MoosePredatorHandler());
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (e.world.isRemote || !(e.entity instanceof EntityWolf)) return;
        final EntityWolf wolf = (EntityWolf) e.entity;
        if (!installed.add(wolf)) return;
        wolf.targetTasks.addTask(6, new EntityAITargetNonTamed(wolf, EntityMoose.class, 5, false) {

            @Override
            public boolean shouldExecute() {
                return MobConfig.wolvesAttackMoose && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return MobConfig.wolvesAttackMoose && !wolf.isTamed() && super.continueExecuting();
            }
        });
    }
}
