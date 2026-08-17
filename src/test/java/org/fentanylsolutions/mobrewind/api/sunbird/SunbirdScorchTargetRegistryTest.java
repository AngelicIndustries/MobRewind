package org.fentanylsolutions.mobrewind.api.sunbird;

import static org.junit.Assert.assertFalse;

import net.minecraft.entity.monster.EntitySkeleton;

import org.junit.Test;

public class SunbirdScorchTargetRegistryTest {

    @Test
    public void classMatchersAreNullSafeForAddonUse() {
        assertFalse(
            SunbirdScorchTargetRegistry.entityClass(EntitySkeleton.class)
                .matches(null));
        assertFalse(SunbirdScorchTargetRegistry.isTarget(null));
    }
}
