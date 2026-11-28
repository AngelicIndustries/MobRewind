package industries.angelic.mobrewind.api.shoebill;

import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;
import industries.angelic.mobrewind.common.entity.EntityShoebill;

/** A catch is rolled once. Integrations may replace its exact item or cancel before any reward is committed. */
@Cancelable
public final class ShoebillFishingEvent extends Event {

    public final EntityShoebill bird;
    public ItemStack reward;

    public ShoebillFishingEvent(EntityShoebill bird, ItemStack reward) {
        this.bird = bird;
        this.reward = reward;
    }
}
