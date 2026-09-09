package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import static org.junit.Assert.*;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

public class BananaFrictionHookTest {

    private List<MethodNode> hooks() throws Exception {
        ClassNode type = new ClassNode();
        try (InputStream stream = getClass().getResourceAsStream(
            "/org/fentanylsolutions/mobrewind/mixins/early/minecraft/MixinEntityLivingBase.class")) {
            assertNotNull(stream);
            new ClassReader(stream).accept(type, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        List<MethodNode> hooks = new ArrayList<>();
        for (MethodNode method : type.methods) if (method.name.startsWith("mobrewind$bananaPeel")) hooks.add(method);
        assertEquals(2, hooks.size());
        return hooks;
    }

    private AnnotationNode annotation(MethodNode method, String suffix) {
        List<AnnotationNode> annotations = new ArrayList<>();
        if (method.visibleAnnotations != null) annotations.addAll(method.visibleAnnotations);
        if (method.invisibleAnnotations != null) annotations.addAll(method.invisibleAnnotations);
        for (AnnotationNode annotation : annotations)
            if (annotation.desc.endsWith("/" + suffix + ";")) return annotation;
        throw new AssertionError("Missing " + suffix + " on " + method.name);
    }

    private Object value(AnnotationNode annotation, String name) {
        int i = annotation.values.indexOf(name);
        assertTrue("Missing " + name, i >= 0);
        return annotation.values.get(i + 1);
    }

    @Test
    public void alternativeLayoutsStillRequireBothSamplingSites() throws Exception {
        for (MethodNode method : hooks()) {
            AnnotationNode group = annotation(method, "Group"), wrapper = annotation(method, "WrapOperation");
            assertEquals("mobrewind$bananaFriction", value(group, "name"));
            assertEquals(2, value(group, "min"));
            assertEquals(0, value(wrapper, "require"));
            assertEquals(0, value(wrapper, "expect"));
        }
    }

    @Test
    public void onlyTheInjectedAlfheimGetterOptsOutOfRemapping() throws Exception {
        boolean field = false, getter = false;
        for (MethodNode method : hooks()) {
            AnnotationNode wrapper = annotation(method, "WrapOperation");
            assertFalse(wrapper.values.contains("remap")); // The enclosing movement method must still remap.
            AnnotationNode at = (AnnotationNode) ((List<?>) value(wrapper, "at")).get(0);
            if ("FIELD".equals(value(at, "value"))) {
                assertEquals("Lnet/minecraft/block/Block;slipperiness:F", value(at, "target"));
                assertFalse(at.values.contains("remap"));
                field = true;
            } else {
                assertEquals("INVOKE", value(at, "value"));
                assertEquals(
                    "Lnet/minecraft/block/Block;getRelativeSlipperiness(Lnet/minecraft/entity/Entity;)F",
                    value(at, "target"));
                assertEquals(false, value(at, "remap"));
                getter = true;
            }
        }
        assertTrue(field && getter);
    }

    @Test
    public void bothLayoutsCorrectTheReceiverAndCallTheirContinuationExactlyOnce() throws Exception {
        for (MethodNode method : hooks()) {
            int delegates = 0, samples = 0;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                assertFalse(
                    "Do not bypass relative friction or other wrappers with a field read",
                    instruction instanceof FieldInsnNode);
                if (!(instruction instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) instruction;
                assertNotEquals("getRelativeSlipperiness", call.name); // No hard linkage to Alfheim's injected API.
                if (call.owner.equals("com/llamalad7/mixinextras/injector/wrapoperation/Operation")
                    && call.name.equals("call")) delegates++;
                if (call.owner.equals("org/fentanylsolutions/mobrewind/common/block/BlockBananaPeel")
                    && call.name.equals("frictionSample")) samples++;
            }
            assertEquals(1, delegates);
            assertEquals(1, samples);
        }
    }
}
