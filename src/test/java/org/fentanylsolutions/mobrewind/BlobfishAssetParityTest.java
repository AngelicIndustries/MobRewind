package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.client.model.ModelBlobfish;
import org.fentanylsolutions.mobrewind.client.model.ModelBlobfishDepressurized;
import org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish;
import org.junit.Test;

public class BlobfishAssetParityTest {

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/blobfish.png", "d31e047fda734ca431e8e88290520d16ee67a607a8d23faadd77ac69a2049332" },
            { "textures/entity/blobfish_depressurized.png",
                "f17c8584ed094e151f154e48623d640ebcbbd27a9208c527554e23c84ad77c00" },
            { "textures/items/blobfish.png", "7a734674eef4a834fd68640ad47f8c4706eba733e8bdd15d5e2d43919a696f64" },
            { "textures/items/blobfish_bucket.png",
                "1a37b4c12559d75f1d08f641abc57603f32f01feec98fde8282af9c2716659e9" },
            { "textures/items/fish_oil.png", "b4fcdf83451c46104ab872053a107688d7a5bb096952f0a152949dec524bebd1" },
            { "textures/mob_effect/oiled.png", "9a08908349ae26e21686caf20ff51c16433bb79f4b4525df8bebc3c689133770" } };
        for (String[] asset : assets) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", asset[0])));
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(asset[0], asset[1], actual.toString());
        }
    }

    @Test
    public void bothHierarchies() {
        ModelBlobfish normal = new ModelBlobfish();
        ModelBlobfishDepressurized blob = new ModelBlobfishDepressurized();
        assertEquals(32, normal.texWidth);
        assertEquals(32, normal.texHeight);
        assertEquals(64, blob.texWidth);
        assertEquals(64, blob.texHeight);
        int count = 0;
        for (Object ignored : normal.getAllParts()) count++;
        assertEquals(7, count);
        count = 0;
        for (Object ignored : blob.getAllParts()) count++;
        assertEquals(7, count);
    }

    @Test
    public void scaleValidation() {
        assertEquals(1, EntityBlobfish.validScale(Float.NaN), 0);
        assertEquals(1, EntityBlobfish.validScale(Float.POSITIVE_INFINITY), 0);
        assertEquals(1, EntityBlobfish.validScale(0), 0);
        assertEquals(1, EntityBlobfish.validScale(-1), 0);
        assertEquals(.25F, EntityBlobfish.validScale(.01F), 0);
        assertEquals(4, EntityBlobfish.validScale(100), 0);
        assertEquals(.75F, EntityBlobfish.validScale(.75F), 0);
        assertEquals(1.25F, EntityBlobfish.validScale(1.25F), 0);
    }
}
