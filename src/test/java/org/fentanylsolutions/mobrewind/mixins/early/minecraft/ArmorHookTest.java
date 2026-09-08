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

public class ArmorHookTest {

    private MethodNode method(String owner, String name) throws Exception {
        ClassNode type = new ClassNode();
        try (InputStream stream = getClass()
            .getResourceAsStream("/org/fentanylsolutions/mobrewind/" + owner + ".class")) {
            assertNotNull(stream);
            new ClassReader(stream).accept(type, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        for (MethodNode method : type.methods) if (method.name.equals(name)) return method;
        throw new AssertionError("Missing method " + name);
    }

    private boolean calls(MethodNode method, String owner, String name) {
        for (AbstractInsnNode instruction : method.instructions.toArray()) if (instruction instanceof MethodInsnNode) {
            MethodInsnNode call = (MethodInsnNode) instruction;
            if (call.owner.equals(owner) && call.name.equals(name)) return true;
        }
        return false;
    }

    @Test
    public void armorHookIsARequiredComposableWrapper() throws Exception {
        MethodNode hook = method("mixins/early/minecraft/MixinEntityPlayer", "mobrewind$turtleArmor");
        boolean wrapper = false;
        for (AnnotationNode annotation : hook.visibleAnnotations) {
            assertFalse(annotation.desc.contains("/Redirect;"));
            if (!annotation.desc.equals("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;")) continue;
            wrapper = true;
            int require = annotation.values.indexOf("require");
            assertTrue(require >= 0);
            assertEquals(1, annotation.values.get(require + 1));
        }
        assertTrue(wrapper);
        assertTrue(hook.desc.contains("Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;"));
    }

    @Test
    public void fallbackDelegatesInsteadOfBypassingOtherArmorMods() throws Exception {
        MethodNode apply = method("common/event/SpikedTurtleShellHandler", "applyArmor");
        assertTrue(calls(apply, "com/llamalad7/mixinextras/injector/wrapoperation/Operation", "call"));
        assertFalse(calls(apply, "net/minecraftforge/common/ISpecialArmor$ArmorProperties", "ApplyArmor"));
    }

    @Test
    public void playersAndMobsShareArmorOverhaulOwnership() throws Exception {
        String owner = "org/fentanylsolutions/mobrewind/common/event/SpikedTurtleShellHandler";
        assertTrue(calls(method("common/event/SpikedTurtleShellHandler", "applyArmor"), owner, "usesModernArmor"));
        assertTrue(
            calls(
                method("mixins/early/minecraft/MixinEntityLivingBase", "mobrewind$turtleMobArmor"),
                owner,
                "usesModernArmor"));
        assertTrue(
            calls(
                method("common/event/SpikedTurtleShellHandler", "usesModernArmor"),
                "cpw/mods/fml/common/Loader",
                "isModLoaded"));
    }
}
