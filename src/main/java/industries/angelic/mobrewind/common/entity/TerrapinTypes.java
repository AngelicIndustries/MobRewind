/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.Random;

/** Alex's Mobs' terrapin species, each with a skin and how common it is; overlay ones are coloured by layers. */
public enum TerrapinTypes {

    GREEN("terrapin_green", 8),
    BLACK("terrapin_black", 11),
    BROWN("terrapin_brown", 10),
    KOOPA("terrapin_koopa", .05F),
    PAINTED("terrapin_painted", 8),
    RED_EARED("terrapin_red_eared", 13),
    OVERLAY("overlay/terrapin_with_overlays", 9);

    private static final int[] DEFAULT_COLORS = { 0xAB4935, 0xC2A629, 0x363533, 0xEBE9E1, 0x60A372, 0xC29B72 };

    public final String texture;
    private final float weight;

    TerrapinTypes(String texture, float weight) {
        this.texture = texture;
        this.weight = weight;
    }

    public static TerrapinTypes random(Random random) {
        float total = 0;
        for (TerrapinTypes type : values()) total += type.weight;
        double sample = random.nextDouble() * total;
        for (TerrapinTypes type : values()) {
            sample -= type.weight;
            if (sample <= 0) return type;
        }
        return GREEN;
    }

    public static int randomColor(Random random) {
        return DEFAULT_COLORS[random.nextInt(DEFAULT_COLORS.length)];
    }

    public static TerrapinTypes of(int ordinal) {
        return values()[Math.max(0, Math.min(values().length - 1, ordinal))];
    }
}
