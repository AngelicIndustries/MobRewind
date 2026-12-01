package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.nbt.NBTTagCompound;

import industries.angelic.behavioral.gametest.TestContext;

/** Saving a mob and loading it again, as a chunk unload and load do. */
final class Reload {

    private Reload() {}

    /**
     * Writes the mob to NBT, removes it and spawns a new one from that NBT; the test removes the new one at its end.
     */
    @SuppressWarnings("unchecked")
    static <E extends EntityLiving> E of(TestContext t, E mob) {
        NBTTagCompound tag = new NBTTagCompound();
        t.check(mob.writeToNBTOptional(tag), mob + " doesn't save");
        mob.worldObj.removeEntity(mob);
        E fresh = (E) EntityList.createEntityFromNBT(tag, mob.worldObj);
        t.check(fresh != null, "no mob from the NBT of " + mob);
        fresh.worldObj.spawnEntityInWorld(fresh);
        t.onEnd(fresh::setDead);
        return fresh;
    }
}
