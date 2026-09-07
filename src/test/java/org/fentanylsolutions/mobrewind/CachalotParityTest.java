package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.cachalot.CachalotRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelCachalotWhale;
import org.junit.Test;

public final class CachalotParityTest {

    @Test
    public void sourceModel() {
        ModelCachalotWhale m = new ModelCachalotWhale();
        int n = 0;
        for (Object p : m.getAllParts()) n++;
        assertEquals(11, n);
        assertEquals(512, m.texWidth);
        assertEquals(512, m.texHeight);
        assertEquals(-60, m.head.rotationPointZ, 0);
        assertEquals(80, m.tail2.rotationPointZ, 0);
    }

    @Test
    public void nullInputs() {
        assertFalse(CachalotRegistry.prey(null));
        assertFalse(CachalotRegistry.food(null));
        assertFalse(CachalotRegistry.habitat(null));
        assertFalse(CachalotRegistry.beach(null));
    }

    @Test
    public void pinnedAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/cachalot/cachalot_whale.png",
                "d09a1a55b1ba78addffb7834c213696d2f47a63f862977d08bae4d620ef34cd3" },
            { "textures/entity/cachalot/cachalot_whale_albino.png",
                "d02b2826303478e17e5678a647bc6df5e02637d6656595b6f18a53d759ccce9c" },
            { "textures/entity/cachalot/cachalot_whale_albino_sleeping.png",
                "d22672640b6e42f12ca233db7d6044e30f89dba93d12bfb032620eb3aa088acc" },
            { "textures/entity/cachalot/cachalot_whale_sleeping.png",
                "9dacde5de347e940dd91b7c16a9f2392b6f261c099002883996c821ebe3cae5c" },
            { "textures/entity/cachalot/whale_echo_0.png",
                "a502faaecd4ba4696fe31dc9e6b69ad6738c232b6637602ee2af713575d929da" },
            { "textures/entity/cachalot/whale_echo_0_green.png",
                "d928c880ff7dd08d74d9b8c6db23618a3886f9b933345dccc8fd1f2634086b9a" },
            { "textures/entity/cachalot/whale_echo_1.png",
                "82f4b7374f475d70e737b4b91ac376d33d2086d1f85ddaa82c1f8a847c0743d6" },
            { "textures/entity/cachalot/whale_echo_1_green.png",
                "8eac7485da42939462756a2d00e70537ef9c1f065aa67a49456882ce34a0f594" },
            { "textures/entity/cachalot/whale_echo_2.png",
                "daef4c305f2e8653d7a8c5f81d5ef0b64293e2de5454f52af4467f778edd0ee8" },
            { "textures/entity/cachalot/whale_echo_2_green.png",
                "319f685849108484e3d41fff57611ae0cefe6887ccf10a3de034ca007066d41f" },
            { "textures/entity/cachalot/whale_echo_3.png",
                "b4b18abf79d412a6a70c4b5ffc940796f5c79b65e9abf70738b4436ea4d35d7f" },
            { "textures/entity/cachalot/whale_echo_3_green.png",
                "6881bb989b89bd92eb2a54332ea52257938235835c4f0be7a0a274115e00865f" },
            { "textures/items/ambergris.png", "dd9e0a9097453c64bec99ec514330e9558005e1bb31bce6a973ebc3826d7bfe0" },
            { "textures/items/cachalot_whale_tooth.png",
                "3ce1467a8728453d65c38497e2ff8bc110ce254c851b4a78b2671f36995a6deb" },
            { "textures/items/echolocator.png", "604a7db577babb793a05d9a4c81fada081c37893d20adc4c81a4a74a7db75ebc" },
            { "textures/items/endolocator.png", "db786a64529be44fd3ccf9dde76ef2d4a6cff3698a91cf0163b6dfec37d849be" },
            { "sounds/cachalot_whale_click_0.ogg", "68c2ea2bb54a8675e6e5e1a93b51924687ad87b660442c4679bd7d0f23dde9d3" },
            { "sounds/cachalot_whale_click_1.ogg", "c88a948c86cb6f628ac87bd58ca477d0c82a83e2ac52c450e0c945ad515e5aa8" },
            { "sounds/cachalot_whale_click_2.ogg", "3df1d79aa7b222b46ac66ab1e563759395fc655110340471f3707b18f4e26252" },
            { "sounds/cachalot_whale_hurt_0.ogg", "3dde3ffdf550ffbecec5b8008c074a4ab0229fdabf38c79681e302f26d6b81e2" },
            { "sounds/cachalot_whale_hurt_1.ogg", "ac85844598d20ed07313ba6b9d8744a3d3a06e583ab02f316b0478c1cc60901a" },
            { "sounds/cachalot_whale_hurt_2.ogg", "015dbc8f454d9de5b4e66d0b6a15d61425ffa8f53e372ebd4b12b2dbabb2ec10" },
            { "sounds/cachalot_whale_idle_0.ogg", "fe4fc7509d2c8032f50733085f153d984052be5b70e4718e34d36cc25d671033" },
            { "sounds/cachalot_whale_idle_1.ogg", "fa8e60486eefdf809bb80236e90da58fcd2062bcb8b8e94f038dfa3a3b591751" },
            { "sounds/cachalot_whale_idle_2.ogg",
                "1d05b06e826da615b7f7ce7aaf02cc4ee694ab654bf228a308537b3fb9ce5bc3" } };
        assertEquals(25, assets.length);
        for (String[] a : assets) {
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + a[0]))))
                hash.append(String.format("%02x", b & 255));
            assertEquals(a[0], a[1], hash.toString());
        }
    }
}
