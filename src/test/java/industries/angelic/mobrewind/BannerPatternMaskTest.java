package industries.angelic.mobrewind;

import static org.junit.Assert.assertEquals;

import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

import org.junit.Test;

/** Et Futurum Requiem draws a pattern only from a 64 by 64 RGBA mask; a grey-and-alpha PNG it skips without a word. */
public final class BannerPatternMaskTest {

    @Test
    public void everyPatternMaskIsRgba() throws Exception {
        for (String key : new String[] { "new_mexico", "australia_0", "australia_1", "brazil", "bear" }) {
            BufferedImage mask = ImageIO
                .read(new File("src/main/resources/assets/minecraft/textures/entity/banner/mobrewind_" + key + ".png"));
            assertEquals(key, BufferedImage.TYPE_4BYTE_ABGR, mask.getType());
            assertEquals(key, 64, mask.getWidth());
            assertEquals(key, 64, mask.getHeight());
        }
    }
}
