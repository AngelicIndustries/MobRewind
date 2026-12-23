package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

import industries.angelic.mobrewind.mixins.early.minecraft.AccessorEntity;

/** What a mob asks about others, and what it tells clients about itself. */
public final class Entities {

    private Entities() {}

    /** Whether it is alive and still in its world: a mob in an unloaded chunk or a player who left stays "alive". */
    public static boolean present(Entity entity) {
        return entity != null && entity.isEntityAlive()
            && entity.worldObj.getEntityByID(entity.getEntityId()) == entity;
    }

    /** Whether the {@code mobGriefing} game rule lets mobs change blocks. */
    public static boolean mayGrief(Entity mob) {
        return mob.worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing");
    }

    /** Its custom data, or null if it has none, where {@code getEntityData} would make and save it some. */
    public static NBTTagCompound existingData(Entity entity) {
        return ((AccessorEntity) entity).mobrewind$getCustomData();
    }

    /** Sends a degree or more of change only: any change has the tracker send the whole mob at once. */
    static void syncAngle(Entity entity, int watcher, float angle) {
        if (Math.abs(
            angle - entity.getDataWatcher()
                .getWatchableObjectFloat(watcher))
            >= 1)
            entity.getDataWatcher()
                .updateObject(watcher, angle);
    }
}
