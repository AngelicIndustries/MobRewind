package org.fentanylsolutions.mobrewind.common.block;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModBlocks {

    public static final BlockCrocodileEgg CROCODILE_EGG = new BlockCrocodileEgg();

    private static boolean registered;

    public static void register() {
        if (registered) throw new IllegalStateException("Mob Rewind blocks are already registered");
        registered = true;
        GameRegistry.registerBlock(CROCODILE_EGG, ItemBlockCrocodileEgg.class, "crocodile_egg");
    }

    private ModBlocks() {}
}
