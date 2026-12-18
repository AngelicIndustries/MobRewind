package industries.angelic.mobrewind.common.integration;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Twilight Forest's items as drops in any dimension: crows drop raven feathers, Wild Mobs' deer drop Twilight Forest
 * venison instead of their own. A pack that swaps Twilight Forest's ravens and deer for these mobs keeps the items
 * its recipes need, such as the magic map focus.
 */
public final class TwilightForestDrops {

    private static final String TF = "TwilightForest";
    private static Item ravenFeather, venisonRaw, venisonCooked, wildVenisonRaw, wildVenisonCooked;
    private static boolean looked;

    /** The feather a crow drops: Twilight Forest's raven feather if it is installed and the option is on. */
    public static Item crowFeather() {
        lookUp();
        return MobConfig.crowsDropRavenFeathers && ravenFeather != null ? ravenFeather : Items.feather;
    }

    public static void register() {
        if (Loader.isModLoaded(TF) && Loader.isModLoaded("wildmobsmod"))
            MinecraftForge.EVENT_BUS.register(new TwilightForestDrops());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void drops(LivingDropsEvent event) {
        if (!MobConfig.deerDropTwilightVenison || event.entityLiving.worldObj.isRemote
            || !"wildmobsmod.Deer".equals(EntityList.getEntityString(event.entityLiving))) return;
        lookUp();
        if (venisonRaw == null || venisonCooked == null) return;
        for (EntityItem drop : event.drops) {
            ItemStack stack = drop.getEntityItem();
            if (stack == null) continue;
            Item swap = stack.getItem() == wildVenisonRaw ? venisonRaw
                : stack.getItem() == wildVenisonCooked ? venisonCooked : null;
            if (swap != null) drop.setEntityItemStack(new ItemStack(swap, stack.stackSize));
        }
    }

    private static void lookUp() {
        if (looked) return;
        looked = true;
        if (!Loader.isModLoaded(TF)) return;
        ravenFeather = GameRegistry.findItem(TF, "item.tfFeather");
        venisonRaw = GameRegistry.findItem(TF, "item.venisonRaw");
        venisonCooked = GameRegistry.findItem(TF, "item.venisonCooked");
        wildVenisonRaw = GameRegistry.findItem("wildmobsmod", "venison");
        wildVenisonCooked = GameRegistry.findItem("wildmobsmod", "cooked_venison");
    }

    private TwilightForestDrops() {}
}
