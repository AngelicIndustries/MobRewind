package industries.angelic.mobrewind.mixins.late.etfuturum;

import static org.junit.Assert.*;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Check emitted annotations rather than source text; dev-only selectors otherwise pass every dev launch. */
public class BrewingStandMixinTargetsTest {

    private static final String MIXIN = "industries/angelic/mobrewind/mixins/late/etfuturum/MixinTileEntityNewBrewingStand";

    private AnnotationNode injection(String handler) throws Exception {
        String name = "/" + MIXIN + ".class";
        ClassNode node = new ClassNode();
        try (InputStream stream = getClass().getResourceAsStream(name)) {
            assertNotNull(stream);
            new ClassReader(stream)
                .accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        for (MethodNode method : node.methods)
            if (method.name.equals(handler)) for (AnnotationNode annotation : method.visibleAnnotations)
                if (annotation.desc.equals("Lorg/spongepowered/asm/mixin/injection/Inject;")) return annotation;
        throw new AssertionError("Missing injection " + handler);
    }

    private Object value(AnnotationNode node, String key) {
        for (int i = 0; i < node.values.size(); i += 2)
            if (key.equals(node.values.get(i))) return node.values.get(i + 1);
        return null;
    }

    @Test
    public void inventoryOverrideHasExactlyOneSelectorForEachRuntime() throws Exception {
        AnnotationNode inject = injection("mobrewind$acceptBottledIngredients");
        List<?> selectors = (List<?>) value(inject, "method");
        String descriptor = "(ILnet/minecraft/item/ItemStack;)Z";
        String selector = "isItemValidForSlot" + descriptor;
        assertEquals(1, selectors.size());
        assertEquals(selector, selectors.get(0));
        assertEquals(Boolean.TRUE, value(inject, "remap"));
        try (InputStream stream = getClass().getResourceAsStream("/mixins.mobrewind.refmap.json")) {
            assertNotNull("Missing generated refmap", stream);
            JsonObject mappings = new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8))
                .getAsJsonObject()
                .getAsJsonObject("mappings");
            assertEquals(
                "Lganymedes01/etfuturum/tileentities/TileEntityNewBrewingStand;func_94041_b" + descriptor,
                mappings.getAsJsonObject(MIXIN)
                    .get(selector)
                    .getAsString());
        }
        assertEquals(Boolean.TRUE, value(inject, "cancellable"));
        assertEquals(1, value(inject, "require"));
        assertEquals(1, value(inject, "allow"));
    }

    @Test
    public void efrPrivateMethodsRemainUnmappedAndRequired() throws Exception {
        String[] handlers = { "mobrewind$checkGazelleHornRecipe", "mobrewind$brewGazelleHornRecipe" };
        String[] methods = { "canBrew", "brewPotions" };
        for (int i = 0; i < methods.length; i++) {
            AnnotationNode inject = injection(handlers[i]);
            List<?> selectors = (List<?>) value(inject, "method");
            assertEquals(1, selectors.size());
            assertEquals(methods[i], selectors.get(0));
            assertEquals(Boolean.FALSE, value(inject, "remap"));
            assertEquals(1, value(inject, "require"));
        }
    }
}
