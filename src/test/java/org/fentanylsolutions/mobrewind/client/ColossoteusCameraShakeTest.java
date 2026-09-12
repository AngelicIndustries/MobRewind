package org.fentanylsolutions.mobrewind.client;

import static org.junit.Assert.*;

import java.lang.reflect.Field;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;

import org.fentanylsolutions.anextratouch.AnExtraTouch;
import org.fentanylsolutions.anextratouch.Config;
import org.fentanylsolutions.anextratouch.handlers.client.camera.ScreenShakeManager;
import org.fentanylsolutions.anextratouch.handlers.client.camera.SoundShakeHandler;
import org.fentanylsolutions.anextratouch.varinstances.VarInstanceClient;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Exercises the real optional AET API without starting a client or opening an audio device. */
public class ColossoteusCameraShakeTest {

    private boolean previousCamera, previousSounds;
    private String[] previousEntries;
    private VarInstanceClient previousClient;
    private long previousMask;
    private Field mask;

    @Before
    public void setup() throws Exception {
        previousCamera = Config.cameraOverhaulEnabled;
        previousSounds = Config.cameraSoundShakesEnabled;
        previousEntries = Config.cameraSoundShakes;
        previousClient = AnExtraTouch.vic;
        Config.cameraOverhaulEnabled = Config.cameraSoundShakesEnabled = true;
        AnExtraTouch.vic = new VarInstanceClient();
        mask = ScreenShakeManager.class.getDeclaredField("instanceMask");
        mask.setAccessible(true);
        previousMask = mask.getLong(null);
        mask.setLong(null, 0);
        configure();
    }

    @After
    public void restore() throws Exception {
        Config.cameraOverhaulEnabled = previousCamera;
        Config.cameraSoundShakesEnabled = previousSounds;
        Config.cameraSoundShakes = previousEntries;
        AnExtraTouch.vic = previousClient;
        if (mask != null) mask.setLong(null, previousMask);
    }

    private void configure(String... entries) {
        Config.cameraSoundShakes = entries;
        AnExtraTouch.vic.soundShakes.populateFromConfig();
    }

    private PlaySoundEvent17 event(String path) {
        return new PlaySoundEvent17(
            null,
            new PositionedSoundRecord(new ResourceLocation("thalassophobia", path), 1, 1, 12, 34, 56),
            SoundCategory.MOBS);
    }

    private int count() throws Exception {
        return Long.bitCount(mask.getLong(null));
    }

    private ScreenShakeManager.Slot onlySlot() throws Exception {
        assertEquals(1, count());
        Field instances = ScreenShakeManager.class.getDeclaredField("instances");
        instances.setAccessible(true);
        return ((ScreenShakeManager.Slot[]) instances.get(null))[Long.numberOfTrailingZeros(mask.getLong(null))];
    }

    private ScreenShakeManager.Slot play(String path) throws Exception {
        mask.setLong(null, 0);
        new ColossoteusCameraShake().onPlaySound(event(path));
        return onlySlot();
    }

    @Test
    public void onlyRoar3DeathAndAllHurtVariantsShake() throws Exception {
        // sounds.json maps roar_near exclusively to roar3, dies to death, and hurt to hurt1/2/3.
        for (String path : new String[] { "entity.colossoteus.roar_near", "entity.colossoteus.dies",
            "entity.colossoteus.hurt" }) {
            ScreenShakeManager.Slot slot = play(path);
            assertEquals(12, slot.position.x, 0);
            assertEquals(34, slot.position.y, 0);
            assertEquals(56, slot.position.z, 0);
        }
        for (String path : new String[] { "entity.colossoteus.roar_far", "entity.colossoteus.shoot", "silence" }) {
            mask.setLong(null, 0);
            new ColossoteusCameraShake().onPlaySound(event(path));
            assertEquals(path, 0, count());
        }
    }

    @Test
    public void strengthAndSustainFollowRoarDeathHurtOrderAtEncounterDistances() throws Exception {
        // Copy values: AET reuses its mutable slots between sounds.
        float[][] profiles = new float[3][];
        String[] paths = { "entity.colossoteus.roar_near", "entity.colossoteus.dies", "entity.colossoteus.hurt" };
        for (int i = 0; i < paths.length; i++) {
            ScreenShakeManager.Slot slot = play(paths[i]);
            assertTrue(slot.trauma <= 1); // AET clamps trauma; larger numbers cannot amplify a shake.
            profiles[i] = new float[] { slot.trauma, slot.radius, slot.lengthInSeconds };
        }
        for (int distance : new int[] { 0, 20, 32 }) for (float time : new float[] { 0, .5F, 1 }) {
            double roar = intensity(profiles[0], distance, time);
            double death = intensity(profiles[1], distance, time);
            double hurt = intensity(profiles[2], distance, time);
            assertTrue(roar > death);
            assertTrue(death > hurt);
        }
        assertTrue(intensity(profiles[0], 20, 1) > .4);
    }

    private double intensity(float[] profile, double distance, double seconds) {
        return profile[0] * Math.pow(Math.max(0, 1 - distance / profile[1]), 2)
            * Math.pow(Math.max(0, 1 - seconds / profile[2]), 2);
    }

    @Test
    public void explicitAetOverrideCreatesExactlyOneShakeRegardlessOfHandlerOrder() throws Exception {
        for (String name : new String[] { "thalassophobia:entity.colossoteus.roar_near",
            "entity.colossoteus.roar_near" }) {
            configure("sound=" + name + ";trauma=0.17;radius=23;frequency=0.6;duration=0.8");
            for (boolean aetFirst : new boolean[] { true, false }) {
                mask.setLong(null, 0);
                PlaySoundEvent17 sound = event("entity.colossoteus.roar_near");
                if (aetFirst) new SoundShakeHandler().onPlaySound(sound);
                new ColossoteusCameraShake().onPlaySound(sound);
                if (!aetFirst) new SoundShakeHandler().onPlaySound(sound);
                ScreenShakeManager.Slot slot = onlySlot();
                assertEquals(.17F, slot.trauma, 0);
                assertEquals(23, slot.radius, 0);
                assertEquals(.8F, slot.lengthInSeconds, 0);
            }
        }
    }

    @Test
    public void zeroStrengthAetOverrideSuppressesOurDefault() throws Exception {
        configure("sound=thalassophobia:entity.colossoteus.hurt;trauma=0");
        PlaySoundEvent17 sound = event("entity.colossoteus.hurt");
        new ColossoteusCameraShake().onPlaySound(sound);
        assertEquals(0, count());
        new SoundShakeHandler().onPlaySound(sound);
        assertEquals(0, onlySlot().trauma, 0);
    }

    @Test
    public void globalAetDisableFlagsAreRespected() throws Exception {
        Config.cameraOverhaulEnabled = false;
        new ColossoteusCameraShake().onPlaySound(event("entity.colossoteus.roar_near"));
        assertEquals(0, count());
        Config.cameraOverhaulEnabled = true;
        Config.cameraSoundShakesEnabled = false;
        new ColossoteusCameraShake().onPlaySound(event("entity.colossoteus.roar_near"));
        assertEquals(0, count());
    }
}
