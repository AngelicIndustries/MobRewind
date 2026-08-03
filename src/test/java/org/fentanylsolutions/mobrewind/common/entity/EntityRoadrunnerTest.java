package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.util.DamageSource;

import org.junit.Test;

public class EntityRoadrunnerTest {

    @Test
    public void recognizesVanillaAndWrappedAnvilDamage() {
        assertTrue(EntityRoadrunner.isDirectlyImmuneTo(DamageSource.anvil));
        assertTrue(EntityRoadrunner.isDirectlyImmuneTo(new DamageSource("anvil")));
        assertFalse(EntityRoadrunner.isDirectlyImmuneTo(DamageSource.fallingBlock));
    }
}
