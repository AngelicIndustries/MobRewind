package org.fentanylsolutions.mobrewind.common.effect;

import net.minecraft.potion.Potion;

/** The source effect's attack-speed modifier is redundant in pre-cooldown 1.7 combat. */
final class PotionOrcasMight extends Potion {

    PotionOrcasMight(int id) {
        super(id, false, 0x4A4A52);
        setPotionName("potion.orcas_might");
        setIconIndex(2, 0);
    }
}
