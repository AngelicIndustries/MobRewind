/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.player.EntityPlayer;

/**
 * Alex's Mobs' {@code IFalconry}: a bird that sits on a player's falconry glove, one at a time, and leaves it when the
 * player swings the glove.
 */
public interface FalconryBird {

    /** The player whose glove it sits on, or null. */
    EntityPlayer perchOwner();

    /** Sends it off the glove of the player swinging it; false if it stays. */
    boolean launch(EntityPlayer player);

    /** The bird sitting on this player's glove, or null. */
    static FalconryBird perchedOn(EntityPlayer player) {
        for (Object o : player.worldObj.loadedEntityList) if (o instanceof FalconryBird) {
            FalconryBird bird = (FalconryBird) o;
            if (((net.minecraft.entity.Entity) o).isEntityAlive() && bird.perchOwner() == player) return bird;
        }
        return null;
    }
}
