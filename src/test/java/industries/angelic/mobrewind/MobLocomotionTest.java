package industries.angelic.mobrewind;

import static org.junit.Assert.*;

import java.io.InputStream;

import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

import industries.angelic.mobrewind.common.entity.EntityShoebill;
import industries.angelic.mobrewind.common.entity.EntitySunbird;
import industries.angelic.mobrewind.common.entity.EntityVoidWorm;
import industries.angelic.mobrewind.common.entity.MobLocomotion;

public class MobLocomotionTest {

    @org.junit.BeforeClass
    public static void register() {
        MobLocomotion.register();
    }

    // Deliberately outside common.entity: integrations inheriting one of our mobs are protected too.
    public static class ExternalShoebill extends EntityShoebill {

        public ExternalShoebill(World world) {
            super(world);
        }
    }

    public static class UnrelatedCow extends EntityCow {

        public UnrelatedCow(World world) {
            super(world);
        }
    }

    @Test
    public void damagePreservesCurrentAnimationRatherThanResettingOrInjectingWalking() {
        for (Class<?> type : new Class<?>[] { EntityShoebill.class, EntitySunbird.class, EntityVoidWorm.class,
            ExternalShoebill.class }) {
            for (float current : new float[] { 0, .2F, .75F, 1 }) {
                assertEquals(current, MobLocomotion.damageLimbAmount(type, current, 1.5F), 0);
            }
        }
    }

    @Test
    public void vanillaPlayersAndOtherModsRetainTheirIncomingValue() {
        for (Class<?> type : new Class<?>[] { EntityCow.class, EntityPlayer.class, UnrelatedCow.class }) {
            assertEquals(1.5F, MobLocomotion.damageLimbAmount(type, .2F, 1.5F), 0);
            assertEquals(.8F, MobLocomotion.damageLimbAmount(type, .2F, .8F), 0);
        }
    }

    @Test
    public void futureRegisteredEntitiesMustRemainInsideAutomaticallyProtectedNamespace() throws Exception {
        ClassNode registration = new ClassNode();
        try (InputStream in = getClass()
            .getResourceAsStream("/industries/angelic/mobrewind/common/entity/ModEntities.class")) {
            assertNotNull(in);
            new ClassReader(in).accept(registration, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        int entities = 0;
        for (MethodNode method : registration.methods) {
            if (!method.name.equals("register")) continue;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (!(instruction instanceof LdcInsnNode) || !(((LdcInsnNode) instruction).cst instanceof Type))
                    continue;
                String name = ((Type) ((LdcInsnNode) instruction).cst).getClassName();
                assertTrue(
                    "New entity must inherit shared locomotion protection: " + name,
                    name.startsWith("industries.angelic.mobrewind.common.entity."));
                entities++;
            }
        }
        assertTrue("Audit must cover the registration method, not an empty fixture", entities >= 50);
    }

    @Test
    public void gaitTracksMovementThenDecaysEvenWithoutVanillaTravel() {
        float amount = MobLocomotion.nextLimbAmount(0, .1, 0);
        assertEquals(.16F, amount, 1E-6F);
        assertEquals(amount, MobLocomotion.nextLimbAmount(0, 0, -.1), 0);
        for (int tick = 0; tick < 60; tick++) amount = MobLocomotion.nextLimbAmount(amount, 0, 0);
        assertTrue(amount < 1E-6);
    }

    @Test
    public void realMovementRemainsBoundedAndEvenStaleLegacyValuesDecay() {
        float amount = 0;
        for (int tick = 0; tick < 300; tick++) {
            amount = MobLocomotion.nextLimbAmount(amount, 10, 10);
            assertTrue(amount >= 0 && amount <= 1);
        }
        amount = 1.5F;
        for (int tick = 0; tick < 60; tick++) amount = MobLocomotion.nextLimbAmount(amount, 0, 0);
        assertTrue(amount < 1E-6);
    }
}
