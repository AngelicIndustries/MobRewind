package org.fentanylsolutions.mobrewind.common.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.junit.Test;

public class GazelleHornBrewingTest {

    @Test
    public void acceptsOnlyOrdinaryStrongSwiftnessMetadata() {
        assertTrue(GazelleHornBrewing.isStrongSwiftnessDamage(8226));
        assertFalse(GazelleHornBrewing.isStrongSwiftnessDamage(8194));
        assertFalse(GazelleHornBrewing.isStrongSwiftnessDamage(8226 | 16384));
    }

    @Test
    public void writesTheExactUpstreamSpeedThreeEffect() {
        NBTTagCompound tag = GazelleHornBrewing.createSpeedIIITag();
        NBTTagCompound effectTag = tag.getTagList("CustomPotionEffects", 10)
            .getCompoundTagAt(0);
        PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(effectTag);

        assertTrue(tag.getBoolean("MobRewindGazelleSpeedIII"));
        assertEquals(Potion.moveSpeed.id, effect.getPotionID());
        assertEquals(2, effect.getAmplifier());
        assertEquals(2200, effect.getDuration());
    }
}
