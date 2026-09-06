package org.fentanylsolutions.mobrewind.common.entity;

import java.util.regex.Pattern;

/** Vanilla's text-stripping helpers are client-only and absent from a real dedicated-server jar. */
final class MobNameVariants {

    private static final Pattern FORMATTING = Pattern.compile("(?i)\u00a7[0-9A-FK-OR]");

    static String strip(String text) {
        return text == null ? null
            : FORMATTING.matcher(text)
                .replaceAll("");
    }

    private MobNameVariants() {}
}
