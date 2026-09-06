package org.fentanylsolutions.mobrewind.common.event;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntityElephant;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.common.network.MobRewindNetwork;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class ElephantInteractionHandler {

    @SubscribeEvent
    public void tossed(net.minecraftforge.event.entity.item.ItemTossEvent event) {
        if (event.entityItem.worldObj.isRemote || !org.fentanylsolutions.mobrewind.api.elephant.ElephantRegistry
            .isBlossom(event.entityItem.getEntityItem())) return;
        event.entityItem.getEntityData()
            .setString(
                "MobRewindThrowerUUID",
                event.player.getUniqueID()
                    .toString());
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new ElephantInteractionHandler());
    }

    @SubscribeEvent
    public void interact(PlayerInteractEvent event) {
        if (event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK
            || !(event.entityPlayer.ridingEntity instanceof EntityElephant)) return;
        ItemStack held = event.entityPlayer.getCurrentEquippedItem();
        if (held == null || held.getItem() != Items.wheat || held.stackSize <= 0) return;
        if (event.world.isRemote) MobRewindNetwork.requestElephantCharge();
        else((EntityElephant) event.entityPlayer.ridingEntity).triggerCharge(event.entityPlayer);
    }

    @SubscribeEvent
    public void harvest(BlockEvent.HarvestDropsEvent event) {
        if (!MobConfig.acaciaBlossomsDropFromLeaves || event.block != Blocks.leaves2
            || (event.blockMetadata & 3) != 0
            || event.isSilkTouching
            || event.world.isRemote
            || event.world.restoringBlockSnapshots) return;
        ItemStack tool = event.harvester == null ? null : event.harvester.getCurrentEquippedItem();
        if (GorillaLeafDropHandler.toolSuppressesBananaDrop(tool)) return;
        int rarity = blossomRarity(MobConfig.acaciaBlossomDropChance, event.fortuneLevel);
        if (rarity < 1 || event.world.rand.nextInt(rarity) == 0)
            event.drops.add(new ItemStack(ModItems.ACACIA_BLOSSOM));
    }

    public static int blossomRarity(int base, int fortune) {
        return base - Math.max(0, fortune) * (int) Math.floor(base * .1F);
    }

    private ElephantInteractionHandler() {}
}
