package org.fentanylsolutions.mobrewind.common.integration;

import org.fentanylsolutions.mobrewind.api.grizzly.GrizzlyBearPreyRegistry;

import makamys.dmod.entity.EntityFox;

final class DModIntegration {

    static void register() {
        GrizzlyBearPreyRegistry.register(EntityFox.class);
    }

    private DModIntegration() {}
}
