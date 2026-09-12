package org.fentanylsolutions.mobrewind.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraftforge.client.event.sound.PlaySoundEvent17;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Only the massive roar3, wounds and death shake the camera when An Extra Touch is installed. */
@SideOnly(Side.CLIENT)
public final class ColossoteusCameraShake {

    private static final class Shake {

        final float trauma, radius, frequency, seconds;

        Shake(float trauma, float radius, float frequency, float seconds) {
            this.trauma = trauma;
            this.radius = radius;
            this.frequency = frequency;
            this.seconds = seconds;
        }
    }

    /** Keyed by sound event, not OGG filename. AET squares both distance falloff and temporal decay. */
    private static final Map<String, Shake> SHAKES = new HashMap<>();

    static {
        // Upstream roar_near contains only colossoteus.roar3; roar_far contains roar and roar2.
        // Wide falloff keeps these substantial at the large animal's normal encounter distances.
        SHAKES.put("thalassophobia:entity.colossoteus.roar_near", new Shake(1F, 128, 1.2F, 5F));
        SHAKES.put("thalassophobia:entity.colossoteus.dies", new Shake(.8F, 112, .8F, 4F));
        // The hurt event randomly selects hurt1, hurt2 or hurt3; all three share this lighter impact.
        SHAKES.put("thalassophobia:entity.colossoteus.hurt", new Shake(.5F, 96, 1.4F, 1.2F));
    }

    public static void register() {
        if (Loader.isModLoaded("anextratouch")) MinecraftForge.EVENT_BUS.register(new ColossoteusCameraShake());
    }

    @SubscribeEvent
    public void onPlaySound(PlaySoundEvent17 event) {
        if (event.sound == null) return;
        Shake shake = SHAKES.get(
            event.sound.getPositionedSoundLocation()
                .toString());
        if (shake == null) return;
        AnExtraTouchShake.shake(
            event.sound.getPositionedSoundLocation()
                .toString(),
            shake.trauma,
            shake.radius,
            shake.frequency,
            shake.seconds,
            event.sound.getXPosF(),
            event.sound.getYPosF(),
            event.sound.getZPosF());
    }
}
