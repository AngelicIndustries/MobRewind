package org.fentanylsolutions.mobrewind.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import industries.angelic.angellib.core.AngelEarlyMixinLoader;

@SuppressWarnings("unused")
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class EarlyMixinLoader extends AngelEarlyMixinLoader {

    @Override
    public void injectData(Map<String, Object> data) {
        super.injectData(data);
        Object directory = data.get("mcLocation");
        if (directory instanceof java.io.File)
            org.fentanylsolutions.mobrewind.thirdparty.ThirdPartyAssets.refresh((java.io.File) directory);
    }

    @Override
    public String getMixinConfig() {
        return "mixins." + MobRewind.MODID + ".early.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {
        List<String> mixins = new ArrayList<>();
        mixins.add("minecraft.AccessorEntity");
        mixins.add("minecraft.MixinPotionCapacity");
        mixins.add("minecraft.AccessorEntityAITasks");
        mixins.add("minecraft.AccessorEntityLiving");
        mixins.add("minecraft.AccessorLivingDamageState");
        mixins.add("minecraft.AccessorVoidWormDragonDamage");
        mixins.add("minecraft.AccessorVoidWormItemUse");
        mixins.add("minecraft.AccessorAnimalLove");
        mixins.add("minecraft.MixinEntityArrow");
        mixins.add("minecraft.MixinEmuProjectileCollisions");
        mixins.add("minecraft.MixinStructureComponent");
        mixins.add("minecraft.MixinSlotCraftingMimicream");
        mixins.add("minecraft.MixinBlockSoulSand");
        mixins.add("minecraft.MixinEntityLivingBase");
        mixins.add("minecraft.MixinWorldServer");
        mixins.add("minecraft.MixinEntityLivingPheromones");
        mixins.add("minecraft.MixinEntityCreaturePheromones");
        mixins.add("minecraft.MixinEntityMoveHelper");
        mixins.add("minecraft.MixinEntityPlayer");
        mixins.add("minecraft.MixinEntitySpider");
        mixins.add("minecraft.MixinPathNavigate");
        mixins.add("minecraft.MixinMobSpawnerBaseLogic");
        mixins.add("minecraft.MixinSpawnerAnimals");
        mixins.add("minecraft.MixinTileEntityBrewingStand");
        mixins.add("minecraft.MixinBrewingPotionSlot");
        mixins.add("minecraft.MixinWorldMultipartProjectiles");
        mixins.add("minecraft.MixinFalconryTracking");
        mixins.add("minecraft.MixinTigerFoliage");
        mixins.add("minecraft.MixinTigerVisibility");
        mixins.add("minecraft.MixinHawkStingMotion");
        if (FMLLaunchHandler.side()
            .isClient()) {
            mixins.add("minecraft.client.MixinLivingDamageGait");
            mixins.add("minecraft.client.MixinStandingMountInput");
            mixins.add("minecraft.client.MixinVoidWormMusic");
            mixins.add("minecraft.client.MixinChunkBiomeFallback");
            mixins.add("minecraft.client.MixinRenderGlobalCockroach");
            mixins.add("minecraft.client.MixinRenderGlobalCachalot");
            mixins.add("minecraft.client.MixinEntityRenderer");
            mixins.add("minecraft.client.MixinClingingPlayerRender");
            mixins.add("minecraft.client.MixinEnderFluRender");
            mixins.add("minecraft.client.MixinFalconryMouse");
            mixins.add("minecraft.client.MixinFalconryMovement");
            mixins.add("minecraft.client.MixinFalconryClicks");
            mixins.add("minecraft.client.MixinMinecraft");
            mixins.add("minecraft.client.MixinNetHandlerPlayClientSprayer");
            mixins.add("minecraft.client.MixinPlayerControllerSprayer");
            mixins.add("minecraft.client.MixinItemRendererSprayer");
        }
        return mixins;
    }
}
