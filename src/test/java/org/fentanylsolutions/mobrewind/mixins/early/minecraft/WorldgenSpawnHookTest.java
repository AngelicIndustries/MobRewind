package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import static org.junit.Assert.*;

import java.io.InputStream;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

public class WorldgenSpawnHookTest {

    @Test
    public void worldgenPredicateWrapsAndDelegatesRatherThanRedirecting() throws Exception {
        ClassNode type = new ClassNode();
        try (InputStream stream = getClass()
            .getResourceAsStream("/org/fentanylsolutions/mobrewind/mixins/early/minecraft/MixinSpawnerAnimals.class")) {
            assertNotNull(stream);
            new ClassReader(stream).accept(type, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        for (MethodNode method : type.methods) {
            if (!method.name.equals("mobrewind$validateWorldgenCrocodileSpawn")) continue;
            boolean wrapper = false, delegates = false;
            for (AnnotationNode annotation : method.visibleAnnotations) {
                assertFalse(annotation.desc.contains("/Redirect;"));
                if (!annotation.desc.equals("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;"))
                    continue;
                wrapper = true;
                int require = annotation.values.indexOf("require");
                assertTrue(require >= 0);
                assertEquals(1, annotation.values.get(require + 1));
            }
            for (AbstractInsnNode instruction : method.instructions.toArray())
                if (instruction instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) instruction;
                    assertFalse(
                        "Must not bypass other mods' spawn checks",
                        call.owner.equals("net/minecraft/world/World")
                            && (call.name.equals("spawnEntityInWorld") || call.name.equals("func_72838_d")));
                    delegates |= call.owner.equals("com/llamalad7/mixinextras/injector/wrapoperation/Operation")
                        && call.name.equals("call");
                }
            assertTrue(wrapper);
            assertTrue(delegates);
            return;
        }
        fail("Missing worldgen predicate hook");
    }
}
