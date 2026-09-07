package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.tarantulahawk.TarantulaHawkRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelTarantulaHawk;
import org.fentanylsolutions.mobrewind.client.model.ModelTarantulaHawkBaby;
import org.fentanylsolutions.mobrewind.common.entity.ai.TarantulaHawkMoveHelper;
import org.junit.Test;

public final class TarantulaHawkParityTest {

    @Test
    public void sourceMeshes() {
        ModelTarantulaHawk a = new ModelTarantulaHawk();
        ModelTarantulaHawkBaby b = new ModelTarantulaHawkBaby();
        int adult = 0, baby = 0;
        for (Object p : a.getAllParts()) adult++;
        for (Object p : b.getAllParts()) baby++;
        assertEquals(17, adult);
        assertEquals(3, baby);
        assertEquals(128, a.texWidth);
        assertEquals(128, a.texHeight);
        assertEquals(64, b.texWidth);
        assertEquals(64, b.texHeight);
    }

    @Test
    public void providerNullBoundaries() {
        assertFalse(TarantulaHawkRegistry.habitat(null));
        assertFalse(TarantulaHawkRegistry.nether(null));
        assertFalse(TarantulaHawkRegistry.flower(null));
        assertFalse(TarantulaHawkRegistry.tame(null));
        assertFalse(TarantulaHawkRegistry.breed(null));
        assertFalse(TarantulaHawkRegistry.prey(null));
    }

    @Test
    public void singleBoundedHeading() {
        for (int yaw = -720; yaw <= 720; yaw++) for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++)
            assertTrue(Math.abs(TarantulaHawkMoveHelper.heading(yaw, x, z) - yaw) <= 15.001);
        assertEquals(35, TarantulaHawkMoveHelper.heading(35, 0, 0), 0);
    }

    @Test
    public void pinnedAssets() throws Exception {
        String[][] entries = {
            { "mobrewind/textures/entity/tarantula_hawk/tarantula_hawk.png",
                "1ff9b4c727bcbadd55890663d47f104f97ecc52b291a86197f9b363228127f61" },
            { "mobrewind/textures/entity/tarantula_hawk/tarantula_hawk_angry.png",
                "698479b2f2cfbdb813b559ab5b1c8698ea56efbfd29888be4fba8abf15cd5b8a" },
            { "mobrewind/textures/entity/tarantula_hawk/tarantula_hawk_baby.png",
                "7b369e6e3f6c53887654eeb11360af557a6ac597780794a99f7d77ba202edda0" },
            { "mobrewind/textures/entity/tarantula_hawk/tarantula_hawk_nether.png",
                "d31226aa2f5bb8c3fc26ad545969f451feedce5ded74095c06ece7a6c4508216" },
            { "mobrewind/textures/entity/tarantula_hawk/tarantula_hawk_nether_angry.png",
                "68bdd19c849f07cf17595e00b601462d310556f3b35af1a26924e363c965bb0e" },
            { "mobrewind/textures/items/tarantula_hawk_elytra.png",
                "e2a71aa19708859dbb65bd1467565ad60c604ee6b48633f16082c036a26a95a2" },
            { "mobrewind/textures/items/tarantula_hawk_elytra_broken.png",
                "f0b2ff22b69c48ecf8fa3eea64ca6ec7c6e60567451bb29f1116f4da14fabdce" },
            { "mobrewind/textures/items/tarantula_hawk_wing.png",
                "47071dc472e996b2d4152755689425c76984a4070eb987aa59c26bc10e7d411e" },
            { "mobrewind/textures/items/tarantula_hawk_wing_fragment.png",
                "0a4fb9500792d73f8ccdb5f597f5ece12a50f74ba766269025650b7dec86e739" },
            { "mobrewind/textures/armor/tarantula_hawk_elytra.png",
                "082459cedf3f0a1211e373616a8943d1a407c30bcc0d09cfcc4cf0346c5c8827" },
            { "mobrewind/textures/mob_effect/debilitating_sting.png",
                "c40e3057d58f7a566f2936aa06117205fac5ce4a53d6d67324e958952ecf5064" },
            { "mobrewind/sounds/tarantula_hawk_hurt_0.ogg",
                "729b3c4e90ca89708f14709f31e05673ac3d8f7e2044eb7f5f23d9fb4af8f9b1" },
            { "mobrewind/sounds/tarantula_hawk_hurt_1.ogg",
                "259f48fa7ba977e6e29e7542424d0401dda4c05b55660b27d5395d166fe2b061" },
            { "mobrewind/sounds/tarantula_hawk_wing_0.ogg",
                "3b113f6edf6499700065b3041178312e543e491094657b7f7086ad4ee1872405" },
            { "mobrewind/sounds/tarantula_hawk_wing_1.ogg",
                "af7cc7f1c8f23cd96262efa95743c28c3fdb25088f6ff0361537172a270bb364" },
            { "mobrewind/sounds/tarantula_hawk_wing_2.ogg",
                "48c1a21d838d992e4773df2c37319e11c515cbd0e5a35a929a59a7b56b9e3aa2" },
            { "minecraft/textures/entity/banner/mobrewind_new_mexico.png",
                "97b8dd1f5b2c6360dc6a70c27c18481b49d485491bc7e6a12ffb2b338138d793" } };
        assertEquals(17, entries.length);
        for (String[] e : entries) {
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/" + e[0]))))
                hash.append(String.format("%02x", b & 255));
            assertEquals(e[0], e[1], hash.toString());
        }
    }
}
