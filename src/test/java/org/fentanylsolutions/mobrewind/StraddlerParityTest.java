package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.api.straddler.StraddlerRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelStraddleboard;
import org.fentanylsolutions.mobrewind.client.model.ModelStraddler;
import org.fentanylsolutions.mobrewind.client.model.ModelStradpole;
import org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard;
import org.fentanylsolutions.mobrewind.common.entity.EntityStraddler;
import org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard;
import org.junit.Test;

public class StraddlerParityTest {

    private static int count(Iterable<?> parts) {
        int n = 0;
        for (Object ignored : parts) n++;
        return n;
    }

    @Test
    public void sourceAdultModel() {
        ModelStraddler m = new ModelStraddler();
        assertEquals(9, count(m.getAllParts()));
        assertEquals(128, m.texWidth);
        assertEquals(128, m.texHeight);
        assertEquals(30, EntityStraddler.ANIMATION_LAUNCH.getDuration());
    }

    @Test
    public void sourceLarvaModel() {
        ModelStradpole m = new ModelStradpole();
        assertEquals(5, count(m.getAllParts()));
        assertEquals(64, m.texWidth);
        assertEquals(64, m.texHeight);
    }

    @Test
    public void sourceBoardModel() {
        ModelStraddleboard m = new ModelStraddleboard();
        assertEquals(7, count(m.getAllParts()));
        assertEquals(128, m.texWidth);
        assertEquals(128, m.texHeight);
    }

    @Test
    public void boardColorsAndDurability() {
        ItemStraddleboard i = new ItemStraddleboard();
        ItemStack s = new ItemStack(i);
        assertEquals(0xADC3D7, ItemStraddleboard.color(s));
        assertFalse(ItemStraddleboard.hasColor(s));
        s.setStackDisplayName("Preserved");
        ItemStraddleboard.setColor(s, 0xFF123456);
        assertEquals(0x123456, ItemStraddleboard.color(s));
        assertEquals("Preserved", s.getDisplayName());
        assertFalse(s.isItemStackDamageable());
        assertTrue(i.isItemTool(s));
        assertEquals(1, i.getItemEnchantability());
    }

    @Test
    public void serverChargeCurveIsBounded() {
        assertEquals(0, EntityStraddleboard.chargeStrength(-100));
        assertEquals(50, EntityStraddleboard.chargeStrength(5));
        assertEquals(100, EntityStraddleboard.chargeStrength(10));
        assertEquals(90, EntityStraddleboard.chargeStrength(11));
        for (int tick = -1; tick < 10000; tick++) {
            int power = EntityStraddleboard.chargeStrength(tick);
            assertTrue(power >= 0 && power <= 100);
        }
    }

    @Test
    public void basaltProviderReturnsCopies() {
        ItemStack original = new ItemStack(new Item(), 3);
        StraddlerRegistry.registerBasaltDrop(() -> original);
        ItemStack copy = StraddlerRegistry.basaltDrop();
        assertNotSame(original, copy);
        copy.stackSize = 1;
        assertEquals(3, original.stackSize);
    }

    @Test
    public void pinnedSourceAssets() throws Exception {
        String[][] assets = {
            { "textures/items/straddleboard_overlay.png",
                "25c0bf62ee83d3f5759486b86d38de4206346b66233848a269dd8de148fa8e70" },
            { "textures/items/straddlite.png", "fd4c867346c23b24ee0125c072c3b15ba1c4848f7bdbd2887265519a246d886c" },
            { "sounds/straddler_idle_0.ogg", "c07b8e0dd28335ef41e97da28afdbfa7ed0c6dc98db9724645200e7b5f98dd0b" },
            { "sounds/straddler_idle_1.ogg", "d0e4da81a461a22ade10153dfd3e5fc4752fee92344c1ffa33b6d5fcdc28bb4f" },
            { "sounds/straddler_idle_2.ogg", "ce81754a5067f3d910cba4723df85a371190a76dd7bb4ab2ae05541aa48d9470" },
            { "sounds/straddler_hurt_0.ogg", "91ec92cc89894d9905982356953a19750a382a744680d664f7eee60daf7d1c82" },
            { "sounds/straddler_hurt_1.ogg", "968aec875ceb578d5deeb1566a7a17a59d109d2bcfdb89332964da3b76de0ba5" },
            { "textures/entity/straddler.png", "ea7679a23bc6ec7bde185c713a0b932cc2a48c11ed809f167decd0f13c5db320" },
            { "textures/entity/stradpole.png", "d48cffdf68c5fff7033e62082538be29d93abb86fc5b51a071c108257e8fdefe" },
            { "textures/entity/straddleboard.png", "db1d2ced7723035581d7c8e124716ad0ebfe0e4d0c2487d2331c0b14f4abd232" },
            { "textures/entity/straddleboard_overlay.png",
                "e94973be8d933bf3ee0d57d411c74224c4a040f4bb9eb5d2f85afe760206e05a" },
            { "textures/items/straddleboard.png", "678a8719c815b9b16dc38802e6b4c8465e300f7b08763268c21e04a310cf9b00" },
            { "textures/items/stradpole_bucket.png",
                "fac4ad758968cb5317f9c36025e46f2165ef0f2ee626cae27534ad2758972167" },
            { "textures/blocks/straddlite_block.png",
                "fb24d968108f3732bcb6bb2e2a88db8b3eaea13e0806b141f71a04117e94c218" } };
        for (String[] asset : assets) {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + asset[0])));
            StringBuilder hash = new StringBuilder();
            for (byte b : bytes) hash.append(String.format("%02x", b & 255));
            assertEquals(asset[0], asset[1], hash.toString());
        }
    }
}
