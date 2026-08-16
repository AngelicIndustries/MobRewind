package org.fentanylsolutions.mobrewind.client.render;

import net.coderbot.iris.Iris;
import net.minecraft.init.Blocks;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Optional per-quad shader material hints supplied by Angelica. */
@SideOnly(Side.CLIENT)
final class AngelicaShaderCompat {

    private AngelicaShaderCompat() {}

    @Optional.Method(modid = "angelica")
    static void beginWaterMaterial() {
        Iris.setShaderMaterialOverride(Blocks.water, 0);
    }

    @Optional.Method(modid = "angelica")
    static void endMaterialOverride() {
        Iris.resetShaderMaterialOverride();
    }
}
