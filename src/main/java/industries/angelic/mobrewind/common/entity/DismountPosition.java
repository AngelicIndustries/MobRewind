package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;

/** Mounts that choose where the server places a dismounting rider, before it sends the position to the player. */
public interface DismountPosition {

    /** The rider's feet in world coordinates, or null for vanilla dismounting. */
    Vec3 dismountPosition(EntityLivingBase rider);
}
