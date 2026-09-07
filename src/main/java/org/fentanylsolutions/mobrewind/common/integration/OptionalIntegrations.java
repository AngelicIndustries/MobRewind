package org.fentanylsolutions.mobrewind.common.integration;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.Loader;

public final class OptionalIntegrations {

    public static void register() {
        if (Loader.isModLoaded("BiomesOPlenty"))
            org.fentanylsolutions.mobrewind.api.kangaroo.KangarooRegistry.registerHabitat(
                b -> b.getClass()
                    .getName()
                    .equals("biomesoplenty.common.biome.overworld.BiomeGenLushDesert"));
        if (Loader.isModLoaded("BiomesOPlenty")) org.fentanylsolutions.mobrewind.api.emu.EmuRegistry.registerHabitat(
            b -> b.getClass()
                .getName()
                .equals("biomesoplenty.common.biome.overworld.BiomeGenLushDesert"));
        if (Loader.isModLoaded("etfuturum")) {
            EtFuturumIntegration.register();
            MobRewind.LOG
                .info("Enabled GTNH Et Futurum Grizzly Bear, Crocodile, Gorilla, Orca, and Sunbird integration");
        }
    }

    private OptionalIntegrations() {}
}
