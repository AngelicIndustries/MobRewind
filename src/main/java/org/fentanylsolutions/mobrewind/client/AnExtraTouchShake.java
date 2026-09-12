package org.fentanylsolutions.mobrewind.client;

import org.fentanylsolutions.anextratouch.AnExtraTouch;
import org.fentanylsolutions.anextratouch.Config;
import org.fentanylsolutions.anextratouch.handlers.client.camera.ScreenShakeManager;
import org.fentanylsolutions.anextratouch.varinstances.configcaches.SoundShakeCache;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Optional camera shakes driven through An Extra Touch's screen shake manager. */
@SideOnly(Side.CLIENT)
final class AnExtraTouchShake {

    private AnExtraTouchShake() {}

    /** Trauma decays quadratically over the duration, and falls off with distance across the radius. */
    @Optional.Method(modid = "anextratouch")
    static void shake(String sound, float trauma, float radius, float frequency, float seconds, double x, double y,
        double z) {
        if (!Config.cameraOverhaulEnabled || !Config.cameraSoundShakesEnabled) return;
        // AET owns explicitly configured sounds (including trauma=0 opt-outs). Do not add a second,
        // hardcoded shake on top of its handler. Match its full-name then path-only lookup semantics.
        SoundShakeCache configured = AnExtraTouch.vic == null ? null : AnExtraTouch.vic.soundShakes;
        if (configured != null && (configured.getSoundShake(sound) != null
            || configured.getSoundShake(sound.substring(sound.indexOf(':') + 1)) != null)) return;
        ScreenShakeManager.Slot slot = ScreenShakeManager.createDirect();
        slot.trauma = trauma;
        slot.radius = radius;
        slot.frequency = frequency;
        slot.lengthInSeconds = seconds;
        slot.position.set(x, y, z);
    }
}
