package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.client.model.ModelCockroach;
import org.fentanylsolutions.mobrewind.client.model.ModelSombrero;
import org.junit.Test;

public class CockroachAssetParityTest {

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/cockroach.png", "2f7c2f6d3244c24d408eae4cd187fa5dfbd1122bb34fbc699290f3f1ba9bcc93" },
            { "textures/items/cockroach_wing_fragment.png",
                "e47e088715c2cf5a8b56b9ae8447d41dbcb46bb83822bd74d4e9c2870494afcd" },
            { "textures/items/cockroach_wing.png", "dca61e526cfddcfb72a8d2015b53ea657115e2cf3cfb16b4702118cd19cf8eda" },
            { "textures/items/cockroach_ootheca.png",
                "b792f24e47f1c85b9df74a5bf77872eadd2c71503e60e901ca439f2feb58a70c" },
            { "textures/items/maraca.png", "d9cb2d5167a0c34a305e0afbbbc1be8ec05fb1baa0454efdd3e454267ebde024" },
            { "textures/items/sombrero.png", "4d66b1740c7eb837d1077cfb327f17c9f2a47697c41ea5870f0e0c64026adc4e" },
            { "textures/items/sombrero_upside_down.png",
                "25c365f0b77abec892af5ab320e26c19be330f921a9ca5e4e87451ec362917dc" },
            { "textures/armor/sombrero.png", "a781ce087a14427d72633cfc9085765a69ab4d9b5807872b8d18618c64dd9173" },
            { "textures/mob_effect/bug_pheromones.png",
                "1d70348bd499ffcc6642b35cd459df682b2538a8ebda1a54f9371900337473a9" },
            { "sounds/cockroach_hurt_0.ogg", "ff2b52535ded8152d9ac52f64befb39707a4700f0a0c0cb2514425e13dc7da68" },
            { "sounds/cockroach_hurt_1.ogg", "362809f75fe2817c60f4992a0413999f6624b714f3851f40033118b85bb809e8" },
            { "sounds/cockroach_hurt_2.ogg", "3ed9290d66dcc80e0a562e59d5e32484deaea114d6ef2987eedbddc56879fccc" },
            { "sounds/maraca_0.ogg", "8d46d7225254f2bc7ab3896f0252c6012cacfbe16d794988bf7ee8a88fb5a4d4" },
            { "sounds/maraca_1.ogg", "f16597c17a6587d1733c9bfd844e256a5ee6e07d9b3c0d37c7e8904b43540e88" },
            { "sounds/maraca_2.ogg", "38cf5e512fcc65b4b2ec99ae89e4f356dffa25b80d8c155460e566aab2a06164" },
            { "sounds/maraca_3.ogg", "874411d0cb815a2b390d55438cadf1ccf9204efaa0635221ede6976ca3039147" },
            { "sounds/la_cucaracha.ogg", "db96a9d92fa641722df89c38b86368ae0e239d8a78be542b7225ec8dd8419484" } };
        for (String[] asset : assets) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", asset[0])));
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(asset[0], asset[1], actual.toString());
        }
    }

    @Test
    public void exactModelHierarchy() {
        ModelCockroach m = new ModelCockroach();
        assertEquals(64, m.texWidth);
        assertEquals(64, m.texHeight);
        int count = 0;
        for (Object part : m.getAllParts()) count++;
        assertEquals(14, count);
        assertEquals(24, m.root.rotationPointY, 0);
        assertEquals(-1.6F, m.abdomen.rotationPointY, 0);
        assertEquals(-2, m.neck.rotationPointZ, 0);
        assertEquals(.6F, m.left_leg_front.rotationPointY, 0);
        assertEquals(.1309F, m.left_leg_front.rotateAngleZ, 0);
        assertEquals(-.5236F, m.left_leg_back.rotateAngleY, 0);
    }

    @Test
    public void sombreroOrientation() {
        ModelSombrero normal = new ModelSombrero(false), silly = new ModelSombrero(true);
        assertEquals(128, normal.textureWidth);
        assertEquals(128, normal.textureHeight);
        assertEquals(0, normal.crown.rotateAngleX, 0);
        assertEquals((float) Math.PI, silly.crown.rotateAngleX, 0);
        assertEquals((float) Math.PI * .1F, silly.brim.rotateAngleZ, 0);
    }
}
