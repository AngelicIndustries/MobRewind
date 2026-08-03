package org.fentanylsolutions.mobrewind.common.integration;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.Loader;

public final class OptionalIntegrations {

    public static void register() {
        if (Loader.isModLoaded("etfuturum")) {
            EtFuturumIntegration.register();
            MobRewind.LOG.info("Enabled GTNH Et Futurum Grizzly Bear integration");
        }
        if (Loader.isModLoaded("dmod")) {
            DModIntegration.register();
            MobRewind.LOG.info("Enabled DMod fox integration");
        }
    }

    private OptionalIntegrations() {}
}
