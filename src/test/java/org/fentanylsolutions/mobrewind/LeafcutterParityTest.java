package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelLeafcutterAnt;
import org.fentanylsolutions.mobrewind.client.model.ModelLeafcutterAntQueen;
import org.junit.Test;

public final class LeafcutterParityTest {

    @Test
    public void sourceMeshes() {
        ModelLeafcutterAnt a = new ModelLeafcutterAnt();
        ModelLeafcutterAntQueen q = new ModelLeafcutterAntQueen();
        int workers = 0, queens = 0;
        for (Object p : a.getAllParts()) workers++;
        for (Object p : q.getAllParts()) queens++;
        assertEquals(15, workers);
        assertEquals(13, queens);
        assertEquals(32, a.texWidth);
        assertEquals(32, a.texHeight);
        assertEquals(128, q.texWidth);
        assertEquals(128, q.texHeight);
        assertEquals(.125F, a.body.rotationPointZ, 0);
        assertEquals(-5, q.head.rotationPointZ, 0);
    }

    @Test
    public void nullProviders() {
        assertFalse(LeafcutterRegistry.food(null));
        assertFalse(LeafcutterRegistry.habitat(null));
        assertFalse(LeafcutterRegistry.anteater(null));
        assertFalse(LeafcutterRegistry.stompImmune(null));
    }

    @Test
    public void exactPinnedAssets() throws Exception {
        String[][] entries = {
            { "textures/entity/leafcutter/leafcutter_ant.png",
                "66714d91e61abe94fd9aab0f386f57caf6f019a828c817db04be844eeaf7bdb5" },
            { "textures/entity/leafcutter/leafcutter_ant_angry.png",
                "63aaa1bbc9ce1a427dfe70b4b540a09d70f777482acab426d11ac2333dfd23d4" },
            { "textures/entity/leafcutter/leafcutter_ant_leaf_0.png",
                "2af7f6dcce8269f0a6da92378aaed9b14acc51eaeeb707c54b2a5d86f6d24db0" },
            { "textures/entity/leafcutter/leafcutter_ant_leaf_1.png",
                "ad670ffdf583f6be02a99637edc63b85b12d5da7ccebb703adc510b3e724cda8" },
            { "textures/entity/leafcutter/leafcutter_ant_leaf_2.png",
                "b000cb1289160c4838439fff63efba82930b16b9431a33f509aa1cbf28346e58" },
            { "textures/entity/leafcutter/leafcutter_ant_queen.png",
                "7270875dcc001dafe6be630c7ef00e444918aeb1a92e65a09fa3fb2554770468" },
            { "textures/entity/leafcutter/leafcutter_ant_queen_angry.png",
                "efb87b247450946947462bda825bdf2b1c77b69741566c0e3db0142ed8adcaa0" },
            { "textures/blocks/leafcutter_ant_chamber.png",
                "91e02fef24e893dcee0ea701d84c0ecfc2a7486df13068ca832fa8eafe304827" },
            { "textures/blocks/leafcutter_ant_chamber_fungus.png",
                "5cad9d0f087b10d32b9af8530b356511ec563dfbf5501ab877a8ae4a21c2fbcc" },
            { "textures/blocks/leafcutter_anthill.png",
                "981a07d44baa47646b46d7f2063ad716fd8b360c32fb9a0dec1be7905036ccff" },
            { "textures/blocks/leafcutter_anthill_top.png",
                "c232b61e14aa048e26a59de76df311a31b73ef8e4bcca4bd784925f1d187f1a8" },
            { "textures/items/gongylidia.png", "68faf6a535c05d33d8a2e96fa7e15d5bcbb70fce6d4a9e397952aca233795ab8" },
            { "textures/items/leafcutter_ant_pupa.png",
                "0851224d3ceed06fbba1bcfce0f9732ad3994cbfedeb7747df3f154c45b69a04" },
            { "sounds/leafcutter_ant_hurt_0.ogg", "fe1609e202658487571d27f3571a0f19ce2faf31440031a2059ae498e24e559a" },
            { "sounds/leafcutter_ant_hurt_1.ogg", "114ffc9d048e06931da2235bbba55892339e2d8e13317a62eb3b2b28c1f7d6cd" },
            { "sounds/leafcutter_ant_queen_hurt_0.ogg",
                "ad122eea987ee714a7b086861d597e9e2fa99ef74d672d1a25a8d8a3c090b4e5" },
            { "sounds/leafcutter_ant_queen_hurt_1.ogg",
                "ef774e0aa3e548506ab0b4b20cebb8555503bb2ba3e58e2ab4a0455130354182" } };
        assertEquals(17, entries.length);
        for (String[] e : entries) {
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + e[0]))))
                hash.append(String.format("%02x", b & 255));
            assertEquals(e[0], e[1], hash.toString());
        }
    }
}
