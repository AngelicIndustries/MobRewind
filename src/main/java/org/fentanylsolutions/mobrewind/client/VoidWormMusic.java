/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.SoundLoadEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.common.entity.EntityVoidWorm;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Exactly one local boss track. Multiple heads cannot mutually suppress one another or leak looping streams. */
public final class VoidWormMusic {

    private static Loop active;
    private int ticks;

    public static void register() {
        VoidWormMusic h = new VoidWormMusic();
        FMLCommonHandler.instance()
            .bus()
            .register(h);
        MinecraftForge.EVENT_BUS.register(h);
    }

    private static boolean audible() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.theWorld != null && mc.thePlayer != null
            && mc.gameSettings.getSoundLevel(SoundCategory.RECORDS) > 0
            && mc.gameSettings.getSoundLevel(SoundCategory.MASTER) > 0;
    }

    private static boolean valid(EntityVoidWorm worm) {
        Minecraft mc = Minecraft.getMinecraft();
        return audible() && worm != null
            && worm.isEntityAlive()
            && !worm.isWormSilent()
            && worm.worldObj == mc.theWorld
            && mc.theWorld.getEntityByID(worm.getEntityId()) == worm
            && mc.thePlayer.getDistanceSqToEntity(worm) < 400 * 400;
    }

    public static boolean active() {
        return active != null && !active.isDonePlaying() && valid(active.worm);
    }

    public static int playingCount() {
        return active() && Minecraft.getMinecraft()
            .getSoundHandler()
            .isSoundPlaying(active) ? 1 : 0;
    }

    private static void stop() {
        if (active != null) {
            active.finish();
            Minecraft.getMinecraft()
                .getSoundHandler()
                .stopSound(active);
            active = null;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ticks++;
        if (active != null && (!valid(active.worm) || active.age > 40 && !Minecraft.getMinecraft()
            .getSoundHandler()
            .isSoundPlaying(active))) stop();
        if (active != null || ticks % 20 != 0 || !audible()) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityVoidWorm nearest = null;
        double best = 400 * 400;
        for (Object o : mc.theWorld.loadedEntityList) if (o instanceof EntityVoidWorm && valid((EntityVoidWorm) o)) {
            EntityVoidWorm worm = (EntityVoidWorm) o;
            double distance = mc.thePlayer.getDistanceSqToEntity(worm);
            if (distance < best) {
                nearest = worm;
                best = distance;
            }
        }
        if (nearest != null) {
            active = new Loop(nearest);
            mc.getSoundHandler()
                .playSound(active);
        }
    }

    @SubscribeEvent
    public void reload(SoundLoadEvent e) {
        stop();
    }

    private static final class Loop extends MovingSound {

        final EntityVoidWorm worm;
        int age;

        Loop(EntityVoidWorm worm) {
            super(new ResourceLocation("mobrewind:music_wormboss"));
            this.worm = worm;
            repeat = true;
            field_147666_i = ISound.AttenuationType.NONE;
            volume = 1;
            field_147663_c = 1;
        }

        void finish() {
            donePlaying = true;
            repeat = false;
        }

        @Override
        public void update() {
            age++;
            if (!valid(worm)) {
                finish();
                return;
            }
            volume = 1;
            field_147663_c = 1;
            xPosF = (float) worm.posX;
            yPosF = (float) worm.posY;
            zPosF = (float) worm.posZ;
        }
    }
}
