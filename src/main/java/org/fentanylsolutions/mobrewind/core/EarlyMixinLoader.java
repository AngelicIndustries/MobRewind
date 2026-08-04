package org.fentanylsolutions.mobrewind.core;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.fentanylsolutions.fentlib.core.FentEarlyMixinLoader;
import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@SuppressWarnings("unused")
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class EarlyMixinLoader extends FentEarlyMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins." + MobRewind.MODID + ".early.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {
        return Arrays.asList(
            "minecraft.AccessorEntity",
            "minecraft.MixinBlockSoulSand",
            "minecraft.MixinEntityMoveHelper",
            "minecraft.MixinEntityPlayer",
            "minecraft.MixinPathNavigate");
    }
}
