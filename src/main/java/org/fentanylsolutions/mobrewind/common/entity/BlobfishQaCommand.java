package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.blobfish.BlobfishInteractEvent;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.item.ItemBlobfishBucket;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Opt-in disposable aquarium, explicitly separate from the player's build. */
public final class BlobfishQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, ticks, passed, failed;
    private boolean active, cancelInteract, cancelPlace, cancelSpawn;
    private EntityBlobfish swimmer, stranded;
    private double distance, minY, maxY;
    private float lastYaw, maxYawStep;
    private boolean escaped;

    public String getCommandName() {
        return "mobrewind_blobfishqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_blobfishqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    public void processCommand(ICommandSender sender, String[] args) {
        String action = args.length == 0 ? "status" : args[0];
        if (action.equals("start")) {
            if (active) throw new net.minecraft.command.CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 3800;
            z = world.getSpawnPoint().posZ + 3800;
            passed = failed = ticks = 0;
            active = true;
            try {
                lease.around(world, x, z);
                for (int dx = -18; dx <= 25; dx++) for (int dz = -18; dz <= 18; dz++) for (int y = 163; y <= 196; y++) {
                    boolean tank = Math.abs(dx) <= 12 && Math.abs(dz) <= 12 && y >= 165 && y <= 180;
                    boolean wall = Math.abs(dx) == 13 && Math.abs(dz) <= 13 || Math.abs(dz) == 13 && Math.abs(dx) <= 13;
                    world.setBlock(
                        x + dx,
                        y,
                        z + dz,
                        tank ? Blocks.water
                            : y <= 164 || wall && y <= 185 || dx >= 14 && y <= 180 ? Blocks.stone : Blocks.air,
                        0,
                        2);
                }
                for (int dz = -1; dz <= 1; dz++) {
                    world.setBlock(x + 13, 180, z + dz, Blocks.stone, 0, 2);
                    for (int y = 181; y <= 185; y++) world.setBlockToAir(x + 13, y, z + dz);
                }
                cleanupEntities();
                immediate();
                cleanupEntities();
                swimmer = fish(.5, 172, .5, false);
                swimmer.setSlimed(true);
                stranded = fish(14.5, 181, .5, false);
                stranded.setSlimed(true);
                distance = 0;
                minY = maxY = swimmer.posY;
                lastYaw = swimmer.rotationYaw;
                maxYawStep = 0;
                escaped = false;
                MobRewind.LOG.info("[BlobfishQA] LIVE_START 600ticks");
            } catch (Throwable error) {
                fail(error);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[BlobfishQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private EntityBlobfish fish(double dx, int y, double dz, boolean frozen) {
        EntityBlobfish fish = new EntityBlobfish(world);
        fish.setLocationAndAngles(x + dx, y, z + dz, 0, 0);
        fish.func_110163_bv();
        fish.setCustomNameTag("BlobfishTraceQA");
        if (frozen) RattlesnakeQaCommand.freeze(fish);
        check("spawn", world.spawnEntityInWorld(fish), "fixture");
        owned.add(fish);
        return fish;
    }

    private void immediate() {
        EntityBlobfish f = fish(.5, 170, .5, true);
        check(
            "attributes",
            f.getMaxHealth() == 8 && Math.abs(f.width - .7) < 1E-5
                && Math.abs(f.height - .45) < 1E-5
                && f.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue() == .25,
            "registered8/.25/.7/.45");
        check("tiny_water", f.handleWaterMovement(), "noninverted box");
        EntityBlobfish natural = new EntityBlobfish(world);
        natural.setPosition(x + 7.5, 170.5, z + .5);
        int oldHeight = MobConfig.blobfishSpawnHeight, oldRoll = MobConfig.blobfishSpawnRolls;
        try {
            MobConfig.blobfishSpawnHeight = 170;
            MobConfig.blobfishSpawnRolls = 0;
            check("natural_height_floor", natural.getCanSpawnHere(), "floorY170 allowed at170.5");
            natural.setPosition(x + 7.5, 171, z + .5);
            check("natural_height_limit", !natural.getCanSpawnHere(), "above170 denied");
        } finally {
            MobConfig.blobfishSpawnHeight = oldHeight;
            MobConfig.blobfishSpawnRolls = oldRoll;
        }
        f.onEntityUpdate();
        check("wet_air", f.getAir() == 2000, "2000");
        check("pressure10", f.hasPressure(), "ten water cells");
        world.setBlockToAir(x, 179, z);
        check("pressure9", !f.hasPressure(), "tenth cell air");
        world.setBlock(x, 179, z, Blocks.stone, 0, 2);
        check("solid_pressure", f.hasPressure(), "solid roof counts");
        world.setBlock(x, 179, z, Blocks.stone_pressure_plate, 0, 2);
        check("plate_forced_solid", f.hasPressure(), "source explicitly forces solid despite thin shape");
        world.setBlock(x, 179, z, Blocks.stone_slab, 0, 2);
        check("slab_solid", f.hasPressure(), "source legacySolid average extent");
        world.setBlock(x, 179, z, Blocks.water, 0, 2);
        world.setBlockToAir(x, 170, z);
        check("current_cell_counts", !f.hasPressure(), "air at feet");
        world.setBlock(x, 170, z, Blocks.water, 0, 2);
        f.setBlobfishScale(.75F);
        check(
            "size_center",
            f.posX == x + .5 && f.posZ == z + .5 && Math.abs(f.width - .525F) < 1E-5 && f.handleWaterMovement(),
            "small scale centered wet");
        f.setBlobfishScale(Float.NaN);
        check("invalid_scale", f.getBlobfishScale() == 1, "finite default");
        EntityBlobfish missing = fish(18.5, 181, .5, true);
        missing.readEntityFromNBT(new NBTTagCompound());
        check("missing_scale", missing.getBlobfishScale() == 1, "not source zero-size");
        missing.setDead();
        f.setPosition(x + 18.5, 181, z + .5);
        f.handleWaterMovement();
        f.setAir(5);
        f.setHealth(8);
        for (int i = 0; i < 5; i++) f.onEntityUpdate();
        check("air_zero_no_damage", f.getAir() == 0 && f.getHealth() == 8, "5ticks");
        int damages = 0;
        for (int i = 0; i < 500; i++) {
            f.setAir(-19);
            f.setHealth(8);
            f.hurtResistantTime = 0;
            f.onEntityUpdate();
            if (f.getHealth() == 7) damages++;
        }
        check("dry_damage_chance", damages > 190 && damages < 310 && f.getAir() == 0, "oneHP=" + damages + "/500");
        f.motionY = -.08;
        f.onLivingUpdate();
        check(
            "grounded_visual_sync",
            f.onGround && (f.getDataWatcher()
                .getWatchableObjectByte(24) & 32) != 0,
            "legacy grounded metadata drives client squish");
        FakePlayer player = new FakePlayer(
            world,
            new GameProfile(UUID.fromString("7d220ff5-6d7c-4b32-9aee-680075a93819"), "BlobfishQaPlayer")) {

            @Override
            protected void onNewPotionEffect(net.minecraft.potion.PotionEffect effect) {}

            @Override
            protected void onChangedPotionEffect(net.minecraft.potion.PotionEffect effect, boolean attributes) {}

            @Override
            protected void onFinishedPotionEffect(net.minecraft.potion.PotionEffect effect) {}
        };
        player.inventory.clearInventory(null, -1);
        player.setPosition(f.posX, f.posY, f.posZ + 1);
        player.capabilities.isCreativeMode = false;
        player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(Items.slime_ball, 3);
        cancelInteract = true;
        check("slime_veto", !f.interact(player) && !f.isSlimed() && player.getHeldItem().stackSize == 3, "unchanged");
        cancelInteract = false;
        check("slime_once", f.interact(player) && f.isSlimed() && player.getHeldItem().stackSize == 2, "one item");
        check("slime_no_repeat", !f.interact(player) && player.getHeldItem().stackSize == 2, "already coated");
        f.setAir(-19);
        f.onEntityUpdate();
        check("slime_breathing", f.getAir() == 2000, "dry immune");
        f.setSlimed(false);
        player.capabilities.isCreativeMode = true;
        check(
            "creative_slime",
            f.interact(player) && f.isSlimed() && player.getHeldItem().stackSize == 2,
            "no consumption");
        player.capabilities.isCreativeMode = false;
        f.setBlobfishScale(1.2F);
        f.setHealth(3);
        NBTTagCompound saved = new NBTTagCompound();
        f.writeEntityToNBT(saved);
        EntityBlobfish restored = fish(20.5, 181, .5, true);
        restored.readEntityFromNBT(saved);
        check(
            "nbt_roundtrip",
            restored.isSlimed() && restored.getBlobfishScale() == 1.2F && restored.getHealth() == 3,
            "slime/size/hp");
        ItemStack filled = f.saveToBucket();
        restored.loadFromBucket(filled);
        check(
            "bucket_roundtrip",
            restored.isFromBucket() && restored.isSlimed()
                && restored.getHealth() == 3
                && restored.getBlobfishScale() == 1.2F
                && restored.getCustomNameTag()
                    .equals(f.getCustomNameTag()),
            "name/slime/size/hp/persistence");
        player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(Items.water_bucket);
        cancelInteract = true;
        check(
            "capture_veto",
            !f.interact(player) && !f.isDead
                && player.getHeldItem()
                    .getItem() == Items.water_bucket,
            "atomic");
        cancelInteract = false;
        check(
            "capture_once",
            f.interact(player) && f.isDead
                && player.getHeldItem()
                    .getItem() == ModItems.BLOBFISH_BUCKET,
            "removed/replaced");
        check("capture_no_repeat", !f.interact(player), "dead");
        ItemBlobfishBucket item = (ItemBlobfishBucket) ModItems.BLOBFISH_BUCKET;
        cancelPlace = true;
        check(
            "release_place_veto",
            !item.empty(world, player, filled, x + 18, 181, z + 3, 1) && world.isAirBlock(x + 18, 181, z + 3),
            "rollback");
        cancelPlace = false;
        cancelSpawn = true;
        check(
            "release_spawn_veto",
            !item.empty(world, player, filled, x + 18, 181, z + 3, 1) && world.isAirBlock(x + 18, 181, z + 3),
            "rollback");
        cancelSpawn = false;
        check("release_commit", item.empty(world, player, filled, x + 18, 181, z + 3, 1), "water+entity");
        world.setBlock(x + 22, 181, z + 8, Blocks.dispenser, 4, 2);
        world.setBlockMetadataWithNotify(x + 22, 181, z + 8, 4, 2);
        net.minecraft.dispenser.IBehaviorDispenseItem dispenser = (net.minecraft.dispenser.IBehaviorDispenseItem) net.minecraft.block.BlockDispenser.dispenseBehaviorRegistry
            .getObject(ModItems.BLOBFISH_BUCKET);
        ItemStack dispensed = dispenser
            .dispense(new net.minecraft.block.BlockSourceImpl(world, x + 22, 181, z + 8), filled.copy());
        check(
            "registered_dispenser",
            dispensed.getItem() == Items.bucket && world.getBlock(x + 21, 181, z + 8)
                .getMaterial() == net.minecraft.block.material.Material.water,
            "real registered behavior returns empty bucket");
        for (Object raw : world.getEntitiesWithinAABB(
            EntityBlobfish.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x + 20, 180, z + 7, x + 23, 184, z + 10)))
            if (!owned.contains(raw)) owned.add((Entity) raw);
        world.setBlockToAir(x + 21, 181, z + 8);
        world.setBlockToAir(x + 18, 181, z + 3);
        for (Object raw : world.getEntitiesWithinAABB(
            EntityBlobfish.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x + 17, 180, z + 2, x + 20, 184, z + 5)))
            if (!owned.contains(raw)) owned.add((Entity) raw);
        ModItems.BLOBFISH.onEaten(new ItemStack(ModItems.BLOBFISH), world, player);
        check(
            "food_poison",
            player.isPotionActive(Potion.poison) && player.getActivePotionEffect(Potion.poison)
                .getDuration() == 120,
            "120ticks");
        player.removePotionEffect(Potion.poison.id);
        boolean oil = MobConfig.fishOilMeme;
        MobConfig.fishOilMeme = true;
        try {
            player.inventory.clearInventory(null, -1);
            ItemStack result = ModItems.FISH_OIL.onEaten(new ItemStack(ModItems.FISH_OIL), world, player);
            check(
                "oil_bottle_effect",
                result.getItem() == Items.glass_bottle && player.getActivePotionEffect(ModEffects.OILED)
                    .getDuration() == 1200
                    && ModItems.FISH_OIL.getMaxItemUseDuration(new ItemStack(ModItems.FISH_OIL)) == 40,
                "40use/1200effect/remainder");
            ItemStack two = new ItemStack(ModItems.FISH_OIL, 2);
            result = ModItems.FISH_OIL.onEaten(two, world, player);
            check(
                "oil_stacked_bottle",
                result == two && two.stackSize == 1 && player.inventory.hasItem(Items.glass_bottle),
                "one bottle");
            player.inventory.clearInventory(null, -1);
            player.capabilities.isCreativeMode = true;
            ModItems.FISH_OIL.onEaten(two, world, player);
            check(
                "oil_creative",
                two.stackSize == 1 && !player.inventory.hasItem(Items.glass_bottle),
                "no cost or bottles");
            player.capabilities.isCreativeMode = false;
            MobConfig.fishOilMeme = false;
            player.removePotionEffect(ModEffects.OILED.id);
            ModItems.FISH_OIL.onEaten(new ItemStack(ModItems.FISH_OIL), world, player);
            check("oil_disabled", !player.isPotionActive(ModEffects.OILED), "toggle");
        } finally {
            MobConfig.fishOilMeme = oil;
        }
        player.setPosition(x + .5, 173, z + .5);
        player.handleWaterMovement();
        player.onGround = false;
        player.setSneaking(false);
        player.motionY = 0;
        ModEffects.OILED.performEffect(player, 0);
        check("oiled_water", Math.abs(player.motionY - .09) < 1E-9, "+.1 then*.9");
        player.setSneaking(true);
        player.motionY = -.2;
        player.fallDistance = 12;
        ModEffects.OILED.performEffect(player, 5);
        check(
            "oiled_sneak",
            Math.abs(player.motionY + .18) < 1E-9 && player.fallDistance == 0,
            "fall reset/no boost/amp ignored");
        player.setPosition(x + 18.5, 181, z + .5);
        for (int dx = 17; dx <= 20; dx++)
            for (int dz = -1; dz <= 1; dz++) world.setBlock(x + dx, 184, z + dz, Blocks.stone, 0, 2);
        player.handleWaterMovement();
        player.setSneaking(false);
        player.motionY = -.2;
        ModEffects.OILED.performEffect(player, 0);
        check("oiled_dry", player.motionY == -.2, "unchanged");
        player.motionY = 0;
        player.inventory.clearInventory(null, -1);
    }

    @SubscribeEvent
    public void interact(BlobfishInteractEvent event) {
        if (cancelInteract && owned.contains(event.entityLiving)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void place(BlockEvent.PlaceEvent event) {
        if (cancelPlace && event.world == world && event.x == x + 18 && event.z == z + 3) event.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent event) {
        if (cancelSpawn && event.world == world && event.entity instanceof EntityBlobfish) event.setCanceled(true);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END || swimmer == null) return;
        try {
            ticks++;
            distance += Math.sqrt(
                Math.pow(swimmer.posX - swimmer.prevPosX, 2) + Math.pow(swimmer.posY - swimmer.prevPosY, 2)
                    + Math.pow(swimmer.posZ - swimmer.prevPosZ, 2));
            minY = Math.min(minY, swimmer.posY);
            maxY = Math.max(maxY, swimmer.posY);
            maxYawStep = Math.max(maxYawStep, Math.abs(MathHelper.wrapAngleTo180_float(swimmer.rotationYaw - lastYaw)));
            lastYaw = swimmer.rotationYaw;
            escaped |= stranded.isInWater();
            if (ticks >= 600) {
                check(
                    "swim_full_ai",
                    swimmer.isEntityAlive() && swimmer.isInWater() && distance > 5,
                    "distance=" + distance + " y=" + minY + ".." + maxY);
                check("bottom_habitat", swimmer.posY < 174 && minY >= 164, "y=" + swimmer.posY);
                check("yaw_rate", maxYawStep <= 3.01, "maxStep=" + maxYawStep);
                check(
                    "dry_escape",
                    escaped && stranded.isEntityAlive(),
                    "water=" + escaped + " pos=" + stranded.posX + "," + stranded.posY);
                finish();
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[BlobfishQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void cleanupEntities() {
        for (Entity entity : owned) entity.setDead();
        owned.clear();
        if (world != null) for (Object raw : world.getEntitiesWithinAABB(
            EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 18, 163, z - 18, x + 26, 197, z + 19)))
            ((Entity) raw).setDead();
    }

    private void finish() {
        active = cancelInteract = cancelPlace = cancelSpawn = false;
        swimmer = stranded = null;
        cleanupEntities();
        lease.close();
        MobRewind.LOG.info("[BlobfishQA] SUMMARY passed={} failed={}", passed, failed);
    }

    private void fail(Throwable error) {
        failed++;
        MobRewind.LOG.error("[BlobfishQA] EXCEPTION", error);
        finish();
    }
}
