package industries.angelic.mobrewind.api.snowleopard;

import net.minecraft.entity.item.EntityItem;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;
import industries.angelic.mobrewind.common.entity.EntitySnowLeopard;

/** Cancellable before a dropped meat transaction consumes, heals or returns a container. */
@Cancelable
public final class SnowLeopardOfferingEvent extends Event {

    public final EntitySnowLeopard leopard;
    public final EntityItem item;

    public SnowLeopardOfferingEvent(EntitySnowLeopard leopard, EntityItem item) {
        this.leopard = leopard;
        this.item = item;
    }
}
