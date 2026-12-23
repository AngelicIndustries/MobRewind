/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.rainbow;

import java.util.Locale;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.mobrewind.common.entity.Entities;
import industries.angelic.mobrewind.common.network.MobRewindNetwork;

/**
 * Alex's Mobs' rainbow jelly look on any living thing: a rainbow, or a flag a renamed jelly picks, shimmering over it.
 * It is kept in the entity's own data, sent to the players who see it, and washed off with a sponge.
 */
public final class Rainbows {

    public static final String TAG = "RainbowTypeAlexsMobs";
    /**
     * By jelly name, as Alex's Mobs' {@code RainbowType}: 1 rainbow, then trans, non-binary, bi, ace, Weezer, Brazil.
     */
    public static final String[] TYPES = { "rainbow", "trans", "nonbi", "bi", "ace", "weezer", "brazil" };

    private Rainbows() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new Rainbows());
    }

    public static int get(Entity entity) {
        NBTTagCompound data = Entities.existingData(entity);
        return data == null ? 0 : data.getInteger(TAG);
    }

    /** Sets it on either side; set on the server, it reaches the players who see the entity. */
    public static void set(Entity entity, int type) {
        entity.getEntityData()
            .setInteger(TAG, type);
        if (!entity.worldObj.isRemote) MobRewindNetwork.sendRainbow(entity, type);
    }

    /** Alex's Mobs' {@code RainbowType.getFromString}, from the jelly's name. */
    public static int typeOf(ItemStack stack) {
        String name = stack.getDisplayName()
            .toLowerCase(Locale.ROOT);
        int type;
        if (name.contains("nonbi") || name.contains("non-bi")) type = 3;
        else if (name.contains("trans")) type = 2;
        else if (name.contains("bi")) type = 4;
        else if (name.contains("asexual") || name.contains("ace")) type = 5;
        else if (name.contains("weezer")) type = 6;
        else if (name.contains("brazil")) type = 7;
        else type = 1;
        return type;
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        int type = get(event.target);
        if (type > 0 && event.entityPlayer instanceof EntityPlayerMP)
            MobRewindNetwork.sendRainbowTo(event.target, type, (EntityPlayerMP) event.entityPlayer);
    }

    private static boolean isDrySponge(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        return item == Item.getItemFromBlock(Blocks.sponge)
            || item == Item.itemRegistry.getObject("etfuturum:sponge") && stack.getItemDamage() == 0;
    }

    /** A sponge used on a rainbow creature, or by a rainbow player in the air, washes the rainbow off. */
    private static boolean wash(EntityPlayer player, EntityLivingBase washed) {
        ItemStack held = player.getCurrentEquippedItem();
        if (get(washed) <= 0 || !isDrySponge(held)) return false;
        if (player.worldObj.isRemote) return true;
        set(washed, 0);
        if (!player.capabilities.isCreativeMode) held.stackSize--;
        Object efr = Item.itemRegistry.getObject("etfuturum:sponge");
        if (efr instanceof Item) {
            ItemStack wet = new ItemStack((Item) efr, 1, 1);
            if (!player.inventory.addItemStackToInventory(wet)) player.dropPlayerItemWithRandomChoice(wet, false);
        }
        player.inventoryContainer.detectAndSendChanges();
        return true;
    }

    @SubscribeEvent
    public void onInteractEntity(EntityInteractEvent event) {
        if (event.target instanceof EntityLivingBase && wash(event.entityPlayer, (EntityLivingBase) event.target))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR) return;
        if (wash(event.entityPlayer, event.entityPlayer)) {
            event.useItem = Event.Result.DENY;
            event.setCanceled(true);
        }
    }
}
