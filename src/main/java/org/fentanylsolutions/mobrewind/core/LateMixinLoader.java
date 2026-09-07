package org.fentanylsolutions.mobrewind.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.fentanylsolutions.mobrewind.MobRewind;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@SuppressWarnings("unused")
@LateMixin
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class LateMixinLoader implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins." + MobRewind.MODID + ".late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<>();
        if (loadedMods.contains("etfuturum")) {
            mixins.add("etfuturum.MixinTileEntityNewBrewingStand");
            mixins.add("etfuturum.MixinNewBrewingPotionSlot");
            mixins.add("etfuturum.MixinHawkElytra");
            mixins.add("etfuturum.MixinHawkTakeoff");
            if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) mixins.add("etfuturum.MixinHawkElytraLayer");
        }
        return mixins;
    }
}
