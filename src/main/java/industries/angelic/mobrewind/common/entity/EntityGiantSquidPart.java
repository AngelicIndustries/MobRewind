/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.mobrewind.common.item.ModItems;

/**
 * One of a giant squid's mantle or tentacle hitboxes: it passes hits to the squid and is never saved on its own. The
 * squid places it each tick along the way its body has turned.
 */
public final class EntityGiantSquidPart extends EntityDragonPart {

    private final EntityGiantSquid squid;

    EntityGiantSquidPart(EntityGiantSquid squid, String name, float size) {
        super(squid, name, size, size);
        this.squid = squid;
    }

    public EntityGiantSquid getParent() {
        return squid;
    }

    @Override
    public boolean canBeCollidedWith() {
        return squid.isEntityAlive();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source != DamageSource.inWall && super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        return squid.interactFirst(player);
    }

    @Override
    public boolean isEntityEqual(Entity other) {
        return other == squid || other == this
            || other instanceof EntityGiantSquidPart && ((EntityGiantSquidPart) other).squid == squid;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.GIANT_SQUID_SPAWN_EGG);
    }
}
