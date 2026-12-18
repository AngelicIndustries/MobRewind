package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityElephant;
import industries.angelic.mobrewind.common.entity.EntityEndergrade;
import industries.angelic.mobrewind.common.entity.EntityGrizzlyBear;
import industries.angelic.mobrewind.common.entity.EntityLaviathan;
import industries.angelic.mobrewind.common.entity.EntityTusklin;

public final class MobRewindMountGameTests {

    private MobRewindMountGameTests() {}

    private static void name(TestContext t, EntityLiving mount, Entity target, boolean creative) {
        EntityPlayer owner = t.player("Owner", 0, -3)
            .gameMode(creative ? WorldSettings.GameType.CREATIVE : WorldSettings.GameType.SURVIVAL)
            .entity();
        if (mount instanceof EntityTameable) {
            EntityTameable pet = (EntityTameable) mount;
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
        t.check("River".equals(mount.getCustomNameTag()), "name missing");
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
}
