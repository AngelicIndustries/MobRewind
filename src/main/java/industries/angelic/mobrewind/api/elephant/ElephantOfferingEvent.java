package industries.angelic.mobrewind.api.elephant;

import net.minecraft.entity.item.EntityItem;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;
import industries.angelic.mobrewind.common.entity.EntityElephant;

/** Before a dropped meal is committed; cancellation leaves the source stack and elephant unchanged. */
@Cancelable
public final class ElephantOfferingEvent extends Event {

    public final EntityElephant elephant;
    public final EntityItem offering;

    public ElephantOfferingEvent(EntityElephant elephant, EntityItem offering) {
        this.elephant = elephant;
        this.offering = offering;
    }
}
