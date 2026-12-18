package industries.angelic.mobrewind.gametest;

import java.util.function.IntSupplier;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityCaiman;
import industries.angelic.mobrewind.common.entity.EntityCosmaw;
import industries.angelic.mobrewind.common.entity.EntityElephant;
import industries.angelic.mobrewind.common.entity.EntityEndergrade;
import industries.angelic.mobrewind.common.entity.EntityFlutter;
import industries.angelic.mobrewind.common.entity.EntityGrizzlyBear;
import industries.angelic.mobrewind.common.entity.EntityKangaroo;
import industries.angelic.mobrewind.common.entity.EntityLaviathan;
import industries.angelic.mobrewind.common.entity.EntityMimicOctopus;
import industries.angelic.mobrewind.common.entity.EntityMudskipper;
import industries.angelic.mobrewind.common.entity.EntitySugarGlider;
import industries.angelic.mobrewind.common.entity.EntityTarantulaHawk;
import industries.angelic.mobrewind.common.entity.EntityTusklin;

public final class MobRewindNameTagGameTests {

    private MobRewindNameTagGameTests() {}

    private static void name(TestContext t, EntityLiving mob, Entity target, boolean creative) {
        EntityPlayer owner = t.player("Owner", 0, -3)
            .gameMode(creative ? WorldSettings.GameType.CREATIVE : WorldSettings.GameType.SURVIVAL)
            .entity();
        if (mob instanceof EntityTameable) {
            EntityTameable pet = (EntityTameable) mob;
            pet.setTamed(true);
            pet.func_152115_b(
                owner.getUniqueID()
                    .toString());
            t.check(pet.func_152114_e(owner), "owner not recognized");
        }
        ItemStack tag = new ItemStack(Items.name_tag).setStackDisplayName("River");
        owner.setCurrentItemOrArmor(0, tag);
        t.check(owner.interactWith(target), "click ignored");
        t.check(owner.ridingEntity == null, "mounted instead of naming");
        t.check("River".equals(mob.getCustomNameTag()), "name missing");
        t.check(
            creative ? owner.getHeldItem() == tag && tag.stackSize == 1 : owner.getHeldItem() == null,
            "wrong tag count");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "a name tag takes priority over mounting a saddled tusklin")
    public static void nameTusklin(TestContext t) {
        EntityTusklin mob = t.spawn(EntityTusklin::new, 0, 0);
        mob.setSaddled(true);
        name(t, mob, mob, false);
    }

    @GameTest(description = "a name tag takes priority over mounting a saddled endergrade")
    public static void nameEndergrade(TestContext t) {
        EntityEndergrade mob = t.spawn(EntityEndergrade::new, 0, 0);
        mob.setSaddled(true);
        name(t, mob, mob, false);
    }

    @GameTest(description = "an owner can name a rideable grizzly bear")
    public static void nameBear(TestContext t) {
        EntityGrizzlyBear mob = t.spawn(EntityGrizzlyBear::new, 0, 0);
        name(t, mob, mob, false);
    }

    @GameTest(description = "an owner can name a rideable elephant")
    public static void nameElephant(TestContext t) {
        EntityElephant mob = t.spawn(EntityElephant::new, 0, 0);
        name(t, mob, mob, false);
    }

    @GameTest(description = "a name tag works on a saddled laviathan's head in survival")
    public static void nameHead(TestContext t) {
        EntityLaviathan mob = t.spawn(EntityLaviathan::new, 0, 0);
        mob.setBodyGear(true);
        name(t, mob, mob.headPart, false);
    }

    @GameTest(description = "a name tag works on a saddled laviathan in creative without consumption")
    public static void nameBody(TestContext t) {
        EntityLaviathan mob = t.spawn(EntityLaviathan::new, 0, 0);
        mob.setBodyGear(true);
        name(t, mob, mob, true);
    }

    private static void namePet(TestContext t, EntityTameable pet, IntSupplier command) {
        int before = command.getAsInt();
        name(t, pet, pet, false);
        t.check(command.getAsInt() == before, "naming changed its command");
    }

    @GameTest(description = "naming a pet cosmaw preserves its orders")
    public static void nameCosmaw(TestContext t) {
        EntityCosmaw mob = t.spawn(EntityCosmaw::new, 0, 0);
        namePet(t, mob, mob::getCommand);
    }

    @GameTest(description = "naming a pet mudskipper preserves its orders")
    public static void nameMudskipper(TestContext t) {
        EntityMudskipper mob = t.spawn(EntityMudskipper::new, 0, 0);
        namePet(t, mob, mob::getCommand);
    }

    @GameTest(description = "naming a pet caiman preserves its orders")
    public static void nameCaiman(TestContext t) {
        EntityCaiman mob = t.spawn(EntityCaiman::new, 0, 0);
        namePet(t, mob, mob::getCommand);
    }

    @GameTest(description = "naming a pet mimic octopus preserves its orders")
    public static void nameMimicOctopus(TestContext t) {
        EntityMimicOctopus mob = t.spawn(EntityMimicOctopus::new, 0, 0);
        namePet(t, mob, mob::getCommand);
    }

    @GameTest(description = "naming a pet tarantula hawk preserves its orders")
    public static void nameTarantulaHawk(TestContext t) {
        EntityTarantulaHawk mob = t.spawn(EntityTarantulaHawk::new, 0, 0);
        namePet(t, mob, mob::getCommand);
    }

    @GameTest(description = "naming a pet flutter preserves its orders")
    public static void nameFlutter(TestContext t) {
        EntityFlutter mob = t.spawn(EntityFlutter::new, 0, 0);
        namePet(t, mob, mob::getCommand);
    }

    @GameTest(description = "naming a pet sugar glider preserves its orders")
    public static void nameSugarGlider(TestContext t) {
        EntitySugarGlider mob = t.spawn(EntitySugarGlider::new, 0, 0);
        namePet(t, mob, mob::getCommand);
    }

    @GameTest(description = "naming a pet kangaroo preserves its orders")
    public static void nameKangaroo(TestContext t) {
        EntityKangaroo mob = t.spawn(EntityKangaroo::new, 0, 0);
        namePet(t, mob, mob::getCommand);
    }
}
