package industries.angelic.mobrewind.api.shoebill;

import net.minecraft.entity.item.EntityItem;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;
import industries.angelic.mobrewind.common.entity.EntityShoebill;

@Cancelable
public final class ShoebillOfferingEvent extends Event {

    public final EntityShoebill bird;
    public final EntityItem offering;

    public ShoebillOfferingEvent(EntityShoebill bird, EntityItem offering) {
        this.bird = bird;
        this.offering = offering;
    }
}
