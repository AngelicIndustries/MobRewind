package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.emu.EmuRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelEmu;
import org.fentanylsolutions.mobrewind.common.entity.EntityEmu;
import org.fentanylsolutions.mobrewind.common.entity.ai.EmuGoals;
import org.junit.Test;

public final class EmuParityTest {

    @Test
    public void patternStackAndReuse() {
        org.fentanylsolutions.mobrewind.common.item.ItemEmuBannerPattern item = new org.fentanylsolutions.mobrewind.common.item.ItemEmuBannerPattern();
        net.minecraft.item.ItemStack stack = new net.minecraft.item.ItemStack(item);
        stack.setStackDisplayName("Custom pattern");
        assertEquals(1, item.getItemStackLimit());
        net.minecraft.item.ItemStack retained = item.getContainerItem(stack);
        assertTrue(retained != stack);
        assertEquals("Custom pattern", retained.getDisplayName());
        assertFalse(item.doesContainerItemLeaveCraftingGrid(stack));
    }

    @Test
    public void exactEfrBannerMask() throws Exception {
        byte[] bytes = Files.readAllBytes(
            Paths.get("src/main/resources/assets/minecraft/textures/entity/banner/mobrewind_australia_1.png"));
        StringBuilder hash = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256")
            .digest(bytes)) hash.append(String.format("%02x", b & 255));
        assertEquals("56fc185fd6134d4e18a2ea6b5d6bb9a73144a3ad965ec14cb18fa87721c8130e", hash.toString());
        java.awt.image.BufferedImage mask = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes));
        // EFR silently skips grayscale+alpha PNGs, even though they load without a GL error.
        assertEquals(java.awt.image.BufferedImage.TYPE_4BYTE_ABGR, mask.getType());
        assertEquals(64, mask.getWidth());
        assertEquals(64, mask.getHeight());
        java.nio.ByteBuffer pixels = java.nio.ByteBuffer.allocate(64 * 64 * 4);
        for (int pixel : mask.getRGB(0, 0, 64, 64, null, 0, 64)) pixels.putInt(pixel);
        hash.setLength(0);
        for (byte b : MessageDigest.getInstance("SHA-256")
            .digest(pixels.array())) hash.append(String.format("%02x", b & 255));
        // Source PNG raw grayscale/alpha samples expanded to RGBA: every channel is unchanged.
        assertEquals("4c98bb464b22fb3bbb3fe58dc4eb84cdc57350025833aff262e8456833c8babc", hash.toString());
    }

    @Test
    public void sourceModelAndAnimations() {
        ModelEmu m = new ModelEmu();
        int parts = 0;
        for (Object ignored : m.getAllParts()) parts++;
        assertEquals(14, parts);
        assertEquals(128, m.texWidth);
        assertEquals(128, m.texHeight);
        assertEquals(10, EntityEmu.ANIMATION_DODGE_LEFT.getDuration());
        assertEquals(10, EntityEmu.ANIMATION_DODGE_RIGHT.getDuration());
        assertEquals(25, EntityEmu.ANIMATION_PECK_GROUND.getDuration());
        assertEquals(20, EntityEmu.ANIMATION_SCRATCH.getDuration());
        assertEquals(30, EntityEmu.ANIMATION_PUZZLED.getDuration());
    }

    @Test
    public void sourceReach() {
        assertEquals(7.94, EmuGoals.Melee.reach(1.1F, .6F), .00001);
    }

    @Test
    public void noMissingProviderBroadening() {
        assertFalse(EmuRegistry.isFood(null));
        assertFalse(EmuRegistry.isHabitat(null));
    }

    @Test
    public void pinnedSourceAssets() throws Exception {
        String[][] assets = {
            { "sounds/emu_hurt_0.ogg", "2bbaa94e571bdad25d01ff99a728d73bc5df0154c340d96b3943a9e4c5d27f37" },
            { "sounds/emu_hurt_1.ogg", "7be8a84ec6c8fdcc7175d0dd9ea99719f01b74f94ad1eb1b65512db083d5e662" },
            { "sounds/emu_hurt_2.ogg", "f851bccd4e3f8691afee2884a16ff4451a3941a6ccfac1b3c7194fe9a70fbe1b" },
            { "sounds/emu_idle_0.ogg", "670fa318e30957a95ad3981e77a7f4873b62fffec0f4fe2d7ca878d2b53a0f10" },
            { "sounds/emu_idle_1.ogg", "7646ecef6a43dec27c0e12c6f219fd6c627c3b4e3fde922d8b0448d80fa728bf" },
            { "sounds/emu_idle_2.ogg", "abd69f118e0c0f17405114ea860da984c0d51e4aaeba822de6beddb22bd56ef0" },
            { "textures/armor/emu_leggings.png", "ce395a436715121a3a2af09b68cc0012f9fbedbe7b5ec5ba746e29f390066391" },
            { "textures/entity/emu.png", "647c1f414a3ae6b70c09c309854c37f00a1e329887023de172fea1271d0ceb8d" },
            { "textures/entity/emu_baby.png", "02908bd48b671fb2f1699a2afe9c4f6bcec65c631a5483d461dd3f5a0a27ad74" },
            { "textures/entity/emu_baby_blonde.png",
                "9d9a6983afc0493811792ffb8aa8650ba25c09077aec99f164b79eb2aff72f50" },
            { "textures/entity/emu_blonde.png", "6a9db1aebd51a66453e68401e6409c729082b9251ef5a5cd2f35df76f1632304" },
            { "textures/entity/emu_blue.png", "784820bc700450a62a9163c54e914d695649615c50ab638d56fed89c95bed2e9" },
            { "textures/items/boiled_emu_egg.png", "76a1f57dcc4460c60b4de88668e4a5c4102152dbb99669e6bce8ad1fc57dbe6f" },
            { "textures/items/emu_egg.png", "1bdca9ee6bf9aa51fb26cdb8ffdb76b91f43528a5bfa3d769ee365ad10f03c75" },
            { "textures/items/emu_feather.png", "50804c51c5495583df34614bdacd4fda312fbd8523937af062b82aaf95d62f6c" },
            { "textures/items/emu_leggings.png", "c8d9b32a5fb283ea68a6c6a4974a573a874f85b1d218d7bcaafd3aaf13f59955" },
            { "textures/items/kangaroo_hide.png",
                "3d610aa334f4abed53f1de46136020b74e675380621ea8805ce247f52383b487" } };
        assertEquals(17, assets.length);
        for (String[] a : assets) {
            byte[] bytes = Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + a[0]));
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(bytes)) hash.append(String.format("%02x", b & 255));
            assertEquals(a[0], a[1], hash.toString());
            assertTrue(bytes.length > 0);
        }
    }
}
