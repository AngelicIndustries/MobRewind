package org.fentanylsolutions.mobrewind.common.effect;

import net.minecraft.potion.Potion;

import org.fentanylsolutions.mobrewind.config.MobConfig;

/** Legacy numeric registration for Mob Rewind status effects. */
public final class ModEffects {

    public static Potion ORCAS_MIGHT;

    public static void register() {
        int id = MobConfig.orcasMightPotionId;
        if (id < 0 || id >= Potion.potionTypes.length) {
            throw new IllegalStateException(
                "Orca's Might potion ID " + id
                    + " is outside the available 0-"
                    + (Potion.potionTypes.length - 1)
                    + " range");
        }
        if (Potion.potionTypes[id] != null) {
            throw new IllegalStateException(
                "Orca's Might potion ID " + id + " is already occupied by " + Potion.potionTypes[id].getName());
        }
        ORCAS_MIGHT = new PotionOrcasMight(id);
    }

    private ModEffects() {}
}
