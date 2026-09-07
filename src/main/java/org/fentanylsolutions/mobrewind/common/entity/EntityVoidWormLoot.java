package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Native item pickup/damage/NBT, but source boss drops have neither gravity nor an expiry timer. */
public final class EntityVoidWormLoot extends EntityItem {

    public EntityVoidWormLoot(World w) {
        super(w);
    }

    @Override
    public void onUpdate() {
        ItemStack s = getEntityItem();
        if (s == null || s.stackSize <= 0) {
            setDead();
            return;
        }
        if (s.getItem()
            .onEntityItemUpdate(this)) return;
        super.onEntityUpdate();
        age = (age + 1) % 30000;
        lifespan = Integer.MAX_VALUE;
        if (delayBeforeCanPickup > 0) delayBeforeCanPickup--;
        motionX = motionY = motionZ = 0;
        fallDistance = 0;
    }

    @Override
    public boolean combineItems(EntityItem other) {
        return false;
    }
}
