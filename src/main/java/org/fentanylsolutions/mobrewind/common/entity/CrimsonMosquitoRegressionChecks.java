package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import org.fentanylsolutions.mobrewind.common.item.ItemBloodSprayer;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Engine-level negative cases omitted by the original happy-path mosquito fixture. */
final class CrimsonMosquitoRegressionChecks {

    interface Check {

        void test(String name, boolean pass, String details);
    }

    static void run(WorldServer world, WorldServer nether, int x, int y, int z, Check check) {
        EntityCrimsonMosquito mosquito = new EntityCrimsonMosquito(world);
        mosquito.setPosition(x, y + 3, z);
        RattlesnakeQaCommand.freeze(mosquito);
        mosquito.readEntityFromNBT(new NBTTagCompound());
        check.test("missing_nbt_scale", mosquito.getMosquitoScale() == 1 && !mosquito.isShooting(), "defaults sane");
        NBTTagCompound malformed = new NBTTagCompound();
        malformed.setFloat("MosquitoScale", Float.NaN);
        malformed.setInteger("BloodLevel", 200);
        malformed.setBoolean("Shooting", true);
        malformed.setInteger("ShootingTicks", -5);
        mosquito.readEntityFromNBT(malformed);
        check.test(
            "malformed_nbt",
            mosquito.getMosquitoScale() == 1 && mosquito.getBloodLevel() == 4 && !mosquito.isShooting(),
            "non-finite scale and impossible shooting state normalized");

        for (DamageSource source : new DamageSource[] { DamageSource.fall, DamageSource.drown, DamageSource.inWall,
            DamageSource.lava, DamageSource.inFire, DamageSource.onFire })
            check.test(
                "immunity_" + source.getDamageType(),
                !mosquito.attackEntityFrom(source, 5) && mosquito.getHealth() == 10,
                "health=" + mosquito.getHealth());
        EntityPig mount = new EntityPig(world);
        mount.setPosition(x, y + 3, z);
        mosquito.mountEntity(mount);
        mosquito.attackEntityFrom(DamageSource.causeMobDamage(mount), 3);
        check.test("same_mount_damage", close(mosquito.getHealth(), 10 - 3 * .333F), "health=" + mosquito.getHealth());
        mosquito.mountEntity(null);

        EntityCrimsonMosquito flight = new EntityCrimsonMosquito(world);
        flight.setPosition(x, y + 8, z);
        flight.setFlying(true);
        RattlesnakeQaCommand.freeze(flight);
        flight.getMoveHelper()
            .setMoveTo(x + 20, y + 8, z, 1);
        flight.getMoveHelper()
            .onUpdateMoveHelper();
        float yaw = flight.rotationYaw;
        flight.motionX = -.4;
        flight.motionY = .2;
        flight.motionZ = .1;
        for (int i = 0; i < 20; i++) flight.getMoveHelper()
            .onUpdateMoveHelper();
        check.test("recoil_keeps_intent_yaw", flight.rotationYaw == yaw && flight.motionX > 0, "yaw=" + yaw);

        EntityMosquitoSpit fromMob = new EntityMosquitoSpit(world, mosquito);
        EntityMosquitoSpit fromLiving = new EntityMosquitoSpit(world, mount, true);
        check.test(
            "spit_fire_all_constructors",
            new EntityMosquitoSpit(world).isImmuneToFire() && fromMob.isImmuneToFire() && fromLiving.isImmuneToFire(),
            "including fired entities");
        EntityPig hit = new EntityPig(world);
        float health = hit.getHealth();
        fromMob.onImpact(new MovingObjectPosition(hit));
        check.test(
            "spit_impact_damage_and_owner",
            fromMob.isDead && hit.getHealth() == health - 4 && fromMob.getThrower() == mosquito,
            "damage=" + (health - hit.getHealth()));
        EntityCrimsonMosquito recipient = new EntityCrimsonMosquito(world);
        fromLiving.onImpact(new MovingObjectPosition(recipient));
        check.test(
            "spit_blood_transfer",
            recipient.getBloodLevel() == 1 && fromLiving.isDead,
            "blood=" + recipient.getBloodLevel());
        EntityMosquitoSpit ballistic = new EntityMosquitoSpit(world);
        ballistic.setPosition(x, y + 15, z);
        ballistic.motionX = 1;
        ballistic.onUpdate();
        check.test(
            "spit_physics",
            close(ballistic.posX, x + 1) && close(ballistic.motionX, .99) && close(ballistic.motionY, -.06),
            "first-step displacement/drag/gravity");
        ballistic.setDead();

        FakePlayer player = new FakePlayer(
            world,
            new GameProfile(UUID.fromString("be06692f-6cf7-4c59-9f7b-8bb9f50019c0"), "MosquitoQaItem"));
        player.setPosition(x, y + 12, z);
        ItemStack sprayer = new ItemStack(ModItems.BLOOD_SPRAYER);
        sprayer.setItemDamage(99);
        player.inventory.mainInventory[0] = sprayer;
        player.inventory.mainInventory[1] = new ItemStack(ModItems.BLOOD_SAC, 2);
        ModItems.BLOOD_SPRAYER.onItemRightClick(sprayer, world, player);
        check.test(
            "sprayer_reload",
            sprayer.getItemDamage() == 0 && player.inventory.mainInventory[1].stackSize == 1,
            "one sac reloads");
        SpawnObserver observer = new SpawnObserver();
        MinecraftForge.EVENT_BUS.register(observer);
        try {
            for (int count = 72000; count > 71994; count--) ModItems.BLOOD_SPRAYER.onUsingTick(sprayer, player, count);
            check.test(
                "sprayer_cadence",
                observer.projectiles.size() == 3 && sprayer.getItemDamage() == 3,
                "six use ticks -> three shots");
            sprayer.setItemDamage(98);
            ModItems.BLOOD_SPRAYER.onUsingTick(sprayer, player, 72000);
            check.test(
                "sprayer_last_shot",
                sprayer.getItemDamage() == 99 && !ItemBloodSprayer.isUsable(sprayer),
                "does not break item");
            ModItems.BLOOD_SPRAYER.onUsingTick(sprayer, player, 71999);
            check.test(
                "sprayer_exhaustion_reload",
                sprayer.getItemDamage() == 0 && player.inventory.mainInventory[1] == null && !player.isUsingItem(),
                "one sac; releases use");
            ModItems.BLOOD_SPRAYER.onItemRightClick(sprayer, world, player);
            check.test(
                "sprayer_reload_cooldown",
                ItemBloodSprayer.isReloading(player) && !player.isUsingItem(),
                "20-tick source cooldown prevents restart");
            player.getEntityData()
                .setLong("MobRewindSprayerReloadUntil", world.getTotalWorldTime());
            sprayer.setItemDamage(99);
            player.inventory.mainInventory[1] = new ItemStack(ModItems.BLOOD_SAC);
            ModItems.BLOOD_SPRAYER.onPlayerStoppedUsing(sprayer, world, player, 71993);
            check.test(
                "sprayer_early_exhaustion_release",
                sprayer.getItemDamage() == 0 && player.inventory.mainInventory[1] == null
                    && ItemBloodSprayer.isReloading(player),
                "release before empty server tick reloads exactly once with cooldown");
            player.getEntityData()
                .setLong("MobRewindSprayerReloadUntil", world.getTotalWorldTime());
            sprayer.setItemDamage(99);
            ModItems.BLOOD_SPRAYER.onItemRightClick(sprayer, world, player);
            check.test("sprayer_no_ammo", sprayer.getItemDamage() == 99, "empty remains empty");
            player.clearItemInUse();
            player.capabilities.isCreativeMode = true;
            player.getEntityData()
                .setLong("MobRewindSprayerReloadUntil", world.getTotalWorldTime() + ItemBloodSprayer.RELOAD_TICKS);
            int creativeShotsBefore = observer.projectiles.size();
            ModItems.BLOOD_SPRAYER.onItemRightClick(sprayer, world, player);
            ModItems.BLOOD_SPRAYER.onUsingTick(sprayer, player, 72000);
            check.test(
                "sprayer_creative",
                sprayer.getItemDamage() == 0 && !player.inventory.hasItem(ModItems.BLOOD_SAC)
                    && observer.projectiles.size() == creativeShotsBefore + 1
                    && player.isUsingItem()
                    && !ItemBloodSprayer.isReloading(player),
                "empty sprayer + zero ammo + pending Survival cooldown fires immediately in Creative");
            for (int count = 71999; count >= 71781; count--) ModItems.BLOOD_SPRAYER.onUsingTick(sprayer, player, count);
            check.test(
                "sprayer_creative_sustained",
                observer.projectiles.size() == creativeShotsBefore + 110 && sprayer.getItemDamage() == 0
                    && player.isUsingItem()
                    && !player.inventory.hasItem(ModItems.BLOOD_SAC),
                "110 shots exceed normal magazine without ammunition");
            player.inventory.mainInventory[1] = new ItemStack(ModItems.BLOOD_SAC, 2);
            sprayer.setItemDamage(99);
            ModItems.BLOOD_SPRAYER.onUsingTick(sprayer, player, 71780);
            check.test(
                "sprayer_creative_preserves_sacs",
                sprayer.getItemDamage() == 0 && player.inventory.mainInventory[1].stackSize == 2
                    && observer.projectiles.size() == creativeShotsBefore + 111
                    && player.isUsingItem(),
                "empty during hold auto-fills free without interrupting fire");
            player.capabilities.isCreativeMode = false;
            player.clearItemInUse();
            player.playerNetServerHandler = new net.minecraft.network.NetHandlerPlayServer(
                net.minecraft.server.MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                player) {

                @Override
                public void sendPacket(net.minecraft.network.Packet packet) {}
            };
            player.theItemInWorldManager.setGameType(net.minecraft.world.WorldSettings.GameType.CREATIVE);
            ItemStack packetSprayer = new ItemStack(ModItems.BLOOD_SPRAYER, 1, 99);
            player.inventory.mainInventory[0] = packetSprayer;
            player.inventory.mainInventory[1] = null;
            int packetShotsBefore = observer.projectiles.size();
            usePacket(player, packetSprayer);
            // This calls EntityPlayer.onUpdate (FakePlayer.onUpdate itself is deliberately a no-op).
            player.onUpdateEntity();
            check.test(
                "sprayer_creative_real_use_packet",
                player.isUsingItem() && observer.projectiles.size() == packetShotsBefore + 1
                    && player.getHeldItem() == packetSprayer
                    && packetSprayer.getItemDamage() == 0
                    && !player.inventory.hasItem(ModItems.BLOOD_SAC),
                "C08 -> ItemInWorldManager Creative restoration -> real player use tick fires server projectile");
            releasePacket(player);
            check.test("sprayer_creative_real_release_packet", !player.isUsingItem(), "C07 release clears server use");
            player.inventory.mainInventory[0] = sprayer;
            player.theItemInWorldManager.setGameType(net.minecraft.world.WorldSettings.GameType.SURVIVAL);
            observer.cancelSpit = true;
            ModItems.BLOOD_SPRAYER.onUsingTick(sprayer, player, 72000);
            check.test("cancelled_sprayer_keeps_charge", sprayer.getItemDamage() == 0, "Forge cancelled projectile");

            EntityFly fly = new EntityFly(nether);
            fly.setPosition(x, y + 4, z);
            RattlesnakeQaCommand.freeze(fly);
            NBTTagCompound flyNbt = new NBTTagCompound();
            fly.writeEntityToNBT(flyNbt);
            flyNbt.setInteger("MosquitoConversionTime", 300);
            fly.readEntityFromNBT(flyNbt);
            observer.cancelMosquito = true;
            fly.onUpdate();
            check.test(
                "cancelled_conversion_keeps_fly",
                observer.cancelledMosquitoes == 1 && !fly.isDead,
                "cancelled=" + observer.cancelledMosquitoes + " dead=" + fly.isDead);
            observer.cancelMosquito = false;
            for (int i = 0; i < 20; i++) fly.onUpdate();
            check.test(
                "conversion_retries_once",
                fly.isDead && observer.mosquitoes.size() == 1,
                "spawned=" + observer.mosquitoes.size());
            fly.setDead();
        } finally {
            MinecraftForge.EVENT_BUS.unregister(observer);
            for (Entity entity : observer.projectiles) entity.setDead();
            for (Entity entity : observer.mosquitoes) entity.setDead();
            player.clearItemInUse();
        }
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private static void usePacket(FakePlayer player, ItemStack stack) {
        // Populated C08/C07 constructors are @SideOnly(CLIENT); dedicated tests use the real decoder.
        net.minecraft.network.PacketBuffer data = new net.minecraft.network.PacketBuffer(
            io.netty.buffer.Unpooled.buffer());
        try {
            data.writeInt(-1);
            data.writeByte(255);
            data.writeInt(-1);
            data.writeByte(255);
            data.writeItemStackToBuffer(stack);
            data.writeByte(0);
            data.writeByte(0);
            data.writeByte(0);
            net.minecraft.network.play.client.C08PacketPlayerBlockPlacement packet = new net.minecraft.network.play.client.C08PacketPlayerBlockPlacement();
            packet.readPacketData(data);
            player.playerNetServerHandler.processPlayerBlockPlacement(packet);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Cannot decode QA use packet", exception);
        } finally {
            data.release();
        }
    }

    private static void releasePacket(FakePlayer player) {
        net.minecraft.network.PacketBuffer data = new net.minecraft.network.PacketBuffer(
            io.netty.buffer.Unpooled.buffer());
        try {
            data.writeByte(5);
            data.writeInt(0);
            data.writeByte(0);
            data.writeInt(0);
            data.writeByte(255);
            net.minecraft.network.play.client.C07PacketPlayerDigging packet = new net.minecraft.network.play.client.C07PacketPlayerDigging();
            packet.readPacketData(data);
            player.playerNetServerHandler.processPlayerDigging(packet);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Cannot decode QA release packet", exception);
        } finally {
            data.release();
        }
    }

    public static final class SpawnObserver {

        final List<Entity> projectiles = new ArrayList<>(), mosquitoes = new ArrayList<>();
        boolean cancelSpit, cancelMosquito;
        int cancelledMosquitoes;

        @SubscribeEvent
        public void join(EntityJoinWorldEvent event) {
            if (event.entity instanceof EntityMosquitoSpit) {
                if (cancelSpit) event.setCanceled(true);
                else projectiles.add(event.entity);
            }
            if (event.entity instanceof EntityCrimsonMosquito) {
                if (cancelMosquito) {
                    cancelledMosquitoes++;
                    event.setCanceled(true);
                } else mosquitoes.add(event.entity);
            }
        }
    }

    private CrimsonMosquitoRegressionChecks() {}
}
