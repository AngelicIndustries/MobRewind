package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import org.fentanylsolutions.mobrewind.client.render.LeafcutterLeafColors;
import org.junit.Test;

public class LeafcutterLeafColorsTest {

    @Test
    public void precoloredLeavesKeepTheirColorAndArgbChannelOrder() {
        assertEquals(0x408020, LeafcutterLeafColors.averageColor(new int[] { 0xFF408020, 0xFF408020 }));
        assertEquals(0xC04020, LeafcutterLeafColors.averageColor(new int[] { 0xFFC04020 }));
        assertEquals(0xC040C0, LeafcutterLeafColors.averageColor(new int[] { 0xFFC040C0 }));
    }

    @Test
    public void transparentBackgroundDoesNotWashOutLeafColor() {
        assertEquals(0x408020, LeafcutterLeafColors.averageColor(new int[] { 0xFF408020, 0x00FFFFFF, 0x00000000 }));
        assertEquals(0x608040, LeafcutterLeafColors.averageColor(new int[] { 0xFF408020, 0xFF808060 }));
    }

    @Test
    public void missingOrEmptyPixelsRequestFallbackRatherThanGreyOrBlack() {
        assertEquals(-1, LeafcutterLeafColors.averageColor(null));
        assertEquals(-1, LeafcutterLeafColors.averageColor(new int[0]));
        assertEquals(-1, LeafcutterLeafColors.averageColor(new int[] { 0x00FFFFFF }));
    }
}
