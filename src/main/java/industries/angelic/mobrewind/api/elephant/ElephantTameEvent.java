package industries.angelic.mobrewind.api.elephant;

import java.util.UUID;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;
import industries.angelic.mobrewind.common.entity.EntityElephant;

/** Legacy Forge has no AnimalTameEvent. Fired before applying delayed blossom ownership. */
@Cancelable
public final class ElephantTameEvent extends Event {

    public final EntityElephant elephant;
    public final UUID owner;

    public ElephantTameEvent(EntityElephant elephant, UUID owner) {
        this.elephant = elephant;
        this.owner = owner;
    }
}
