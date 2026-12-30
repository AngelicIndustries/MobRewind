package industries.angelic.mobrewind.client.render;

import net.coderbot.iris.Iris;
import net.coderbot.iris.gbuffer_overrides.matching.SpecialCondition;
import net.coderbot.iris.layer.GbufferPrograms;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.model.ModelBase;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Optional per-quad shader material hints supplied by Angelica. */
@SideOnly(Side.CLIENT)
final class AngelicaShaderCompat {

    private static final boolean ANGELICA = Loader.isModLoaded("angelica");

    private AngelicaShaderCompat() {}

    // EyePassRenderer was added in Angelica 2.2.30. Older releases also support scoped ENTITY_EYES.
    static ModelBase eyes(ModelBase model) {
        if (!ANGELICA) return model;
        return new ModelBase() {

            @Override
            public void render(Entity entity, float stride, float amount, float age, float yaw, float pitch,
                float unit) {
                emissive(() -> model.render(entity, stride, amount, age, yaw, pitch, unit));
            }
        };
    }

    private static boolean shadowPass() {
        return ANGELICA && renderingShadows();
    }

    @Optional.Method(modid = "angelica")
    private static boolean renderingShadows() {
        return IrisApi.getInstance()
            .isRenderingShadowPass();
    }

    /** Only the mask belongs in the eyes program, even when other layers follow in the same method. */
    static void emissive(Runnable draw) {
        if (!ANGELICA) {
            draw.run();
            return;
        }
        if (shadowPass()) return;
        beginEntityEyesPass();
        try {
            draw.run();
        } finally {
            endSpecialRenderPass();
        }
    }

    @Optional.Method(modid = "angelica")
    static void beginWaterMaterial() {
        Iris.setShaderMaterialOverride(Blocks.water, 0);
    }

    @Optional.Method(modid = "angelica")
    static void endMaterialOverride() {
        Iris.resetShaderMaterialOverride();
    }

    @Optional.Method(modid = "angelica")
    static void beginEntityEyesPass() {
        GbufferPrograms.setupSpecialRenderCondition(SpecialCondition.ENTITY_EYES);
    }

    @Optional.Method(modid = "angelica")
    static void beginGlintPass() {
        GbufferPrograms.setupSpecialRenderCondition(SpecialCondition.GLINT);
    }

    @Optional.Method(modid = "angelica")
    static void endSpecialRenderPass() {
        GbufferPrograms.teardownSpecialRenderCondition();
    }
}
