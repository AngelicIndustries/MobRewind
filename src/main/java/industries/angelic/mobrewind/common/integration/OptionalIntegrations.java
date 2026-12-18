package industries.angelic.mobrewind.common.integration;

import cpw.mods.fml.common.Loader;
import industries.angelic.mobrewind.MobRewind;

public final class OptionalIntegrations {

    public static void register() {
        if (Loader.isModLoaded("BiomesOPlenty")) {
            industries.angelic.mobrewind.api.tiger.TigerRegistry.registerHabitat(b -> {
                String name = b.getClass()
                    .getName();
                return name.equals("biomesoplenty.common.biome.overworld.BiomeGenBambooForest")
                    || name.equals("biomesoplenty.common.biome.overworld.BiomeGenCherryBlossomGrove");
            });
            industries.angelic.mobrewind.api.tiger.TigerRegistry.registerBamboo(
                b -> b.getClass()
                    .getName()
                    .equals("biomesoplenty.common.blocks.BlockBamboo"));
        }
        if (Loader.isModLoaded("BiomesOPlenty"))
            industries.angelic.mobrewind.api.kangaroo.KangarooRegistry.registerHabitat(
                b -> b.getClass()
                    .getName()
                    .equals("biomesoplenty.common.biome.overworld.BiomeGenLushDesert"));
        if (Loader.isModLoaded("BiomesOPlenty")) industries.angelic.mobrewind.api.emu.EmuRegistry.registerHabitat(
            b -> b.getClass()
                .getName()
                .equals("biomesoplenty.common.biome.overworld.BiomeGenLushDesert"));
        TwilightForestDrops.register();
        if (Loader.isModLoaded("etfuturum")) {
            EtFuturumIntegration.register();
            MobRewind.LOG
                .info("Enabled GTNH Et Futurum Grizzly Bear, Crocodile, Gorilla, Orca, and Sunbird integration");
        }
    }

    private OptionalIntegrations() {}
}
