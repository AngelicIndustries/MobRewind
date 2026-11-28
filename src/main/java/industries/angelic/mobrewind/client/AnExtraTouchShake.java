package industries.angelic.mobrewind.client;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.anextratouch.AnExtraTouch;
import industries.angelic.anextratouch.Config;
import industries.angelic.anextratouch.handlers.client.camera.ScreenShakeManager;
import industries.angelic.anextratouch.varinstances.configcaches.SoundShakeCache;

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
