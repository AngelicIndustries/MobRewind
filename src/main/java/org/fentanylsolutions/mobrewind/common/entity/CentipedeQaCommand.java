package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerBrewingStand;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.event.CentipedeEquipmentHandler;
import org.fentanylsolutions.mobrewind.common.item.CentipedeBrewing;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public final class CentipedeQaCommand extends CommandBase {

    private final QaChunkLease chunks = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, stage, ticks, passed, failed, hits, lastHit = -1;
    private EntityCaveCentipede mob;
    private EntityCow victim;
    private boolean cleanParts = true;
    private float previousYaw;
    private double maxTurn, maxGap, maxMotion;

    public String getCommandName() {
        return "mobrewind_centipedeqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_centipedeqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    public void processCommand(ICommandSender sender, String[] args) {
        String action = args.length == 0 ? "status" : args[0];
        if (action.equals("start")) {
            if (stage != 0) throw new net.minecraft.command.CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 2300;
            z = world.getSpawnPoint().posZ + 2300;
            passed = failed = 0;
            try {
                chunks.around(world, x, z);
                clean();
                prepare();
                immediate();
                next(1);
            } catch (Throwable t) {
                fail(t);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[CentipedeQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private AxisAlignedBB area() {
        return AxisAlignedBB.getBoundingBox(x - 26, 175, z - 26, x + 26, 207, z + 26);
    }

    private void prepare() {
        for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) for (int y = 178; y <= 197; y++)
            world.setBlock(x + dx, y, z + dz, y <= 180 ? Blocks.stone : Blocks.air, 0, 2);
    }

    private void clean() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null) for (Object o : world.getEntitiesWithinAABB(Entity.class, area()))
            if (!(o instanceof EntityPlayer)) ((Entity) o).setDead();
    }

    private <T extends Entity> T add(T entity, double dx, double dz) {
        entity.setLocationAndAngles(x + dx, 181, z + dz, 0, 0);
        if (entity instanceof EntityLiving) ((EntityLiving) entity).setCustomNameTag("CentipedeTraceQA");
        check(
            "spawn",
            world.spawnEntityInWorld(entity),
            entity.getClass()
                .getSimpleName());
        owned.add(entity);
        return entity;
    }

    private EntityCaveCentipede centipede(double dx, double dz) {
        EntityCaveCentipede e = add(new EntityCaveCentipede(world), dx, dz);
        e.updateSegments();
        return e;
    }

    private EntityCow cow(double dx, double dz, boolean immune) {
        EntityCow c = add(new EntityCow(world) {

            @Override
            public boolean isPotionApplicable(PotionEffect effect) {
                return !(immune && effect.getPotionID() == Potion.poison.id) && super.isPotionApplicable(effect);
            }

            @Override
            public void knockBack(Entity source, float damage, double dx, double dz) {}

            @Override
            public boolean canBePushed() {
                return false;
            }
        }, dx, dz);
        RattlesnakeQaCommand.freeze(c);
        c.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        c.setHealth(200);
        return c;
    }

    private void immediate() {
        EntityCaveCentipede e = centipede(.5, .5);
        RattlesnakeQaCommand.freeze(e);
        e.updateSegments();
        check(
            "attributes",
            e.getMaxHealth() == 35 && e.getTotalArmorValue() == 6
                && near(e.width, .9)
                && near(e.height, .9)
                && e.stepHeight == 3
                && near(
                    e.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue(),
                    .22)
                && e.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getAttributeValue() == .5,
            "35/8/6/.22/.9/step3/kbr.5");
        check(
            "arthropod_leash",
            e.getCreatureAttribute() == net.minecraft.entity.EnumCreatureAttribute.ARTHROPOD && e.allowLeashing(),
            "arthropod leash");
        for (int count = 1; count <= 8; count++) {
            e.setSegmentCount(count);
            e.updateSegments();
            int active = 0, tail = 0;
            for (EntityCaveCentipedePart p : e.getSegments()) if (p.isActive()) {
                active++;
                if (p.isTail()) tail++;
            }
            check("count_" + count, active == count && tail == 1, "one tail");
        }
        e.setSegmentCount(999);
        check("bounded_count", e.getSegmentCount() == 8, "NBT allocation bounded");
        e.setSegmentCount(5);
        e.updateSegments();
        check(
            "source_flat_spacing",
            near(e.getDistanceToEntity(e.getSegments()[0]), .925)
                && near(e.getSegments()[0].getDistanceToEntity(e.getSegments()[1]), .975),
            ".925/.975");
        NBTTagCompound tag = new NBTTagCompound();
        e.writeEntityToNBT(tag);
        EntityCaveCentipede reload = new EntityCaveCentipede(world);
        reload.readEntityFromNBT(tag);
        check("nbt", reload.getSegmentCount() == 5 && !tag.hasKey("ChildUUID"), "one head save, no orphan UUID chain");
        ByteBuf bytes = Unpooled.buffer();
        try {
            e.writeSpawnData(bytes);
            EntityCaveCentipede client = new EntityCaveCentipede(world);
            client.setPosition(e.posX, e.posY, e.posZ);
            client.readSpawnData(bytes);
            boolean exact = client.getSegmentCount() == 5;
            for (int i = 0; i < 5; i++)
                exact &= client.getSegments()[i].getDistanceSqToEntity(e.getSegments()[i]) < 1E-8;
            check("spawn_snapshot", exact && bytes.readableBytes() == 0, "late join curve");
        } finally {
            bytes.release();
        }
        float before = e.getHealth();
        e.getSegments()[4].attackEntityFrom(DamageSource.generic, 5);
        float tailDamage = before - e.getHealth();
        e.hurtResistantTime = 0;
        before = e.getHealth();
        e.attackEntityFrom(DamageSource.generic, 5);
        check(
            "multipart_once",
            tailDamage > 0 && near(before - e.getHealth(), tailDamage),
            "same armored head damage=" + tailDamage);
        e.hurtResistantTime = 0;
        before = e.getHealth();
        e.getSegments()[7].attackEntityFrom(DamageSource.generic, 5);
        check("inactive_no_damage", e.getHealth() == before, "inactive part");
        EntityCaveCentipedePart rear = e.getSegments()[4];
        net.minecraft.entity.projectile.EntityArrow arrow = new net.minecraft.entity.projectile.EntityArrow(world);
        arrow.setPosition(rear.posX - 2, rear.posY + .45, rear.posZ);
        arrow.setThrowableHeading(1, 0, 0, 1, 0);
        check(
            "projectile_rear_query",
            world.getEntitiesWithinAABBExcludingEntity(arrow, rear.boundingBox.expand(.1, .1, .1))
                .contains(rear),
            "tail outside head box");
        e.hurtResistantTime = 0;
        before = e.getHealth();
        for (int i = 0; i < 4; i++) arrow.onUpdate();
        check("actual_arrow_rear_hit", e.getHealth() < before, "head health=" + e.getHealth());
        arrow.setDead();
        check("wall_immunity", !e.attackEntityFrom(DamageSource.inWall, 5), "in-wall immune");
        e.setHealth(35);
        EntityCow c = cow(.5, 1.5, false);
        EnumDifficulty difficulty = world.difficultySetting;
        try {
            for (EnumDifficulty d : new EnumDifficulty[] { EnumDifficulty.EASY, EnumDifficulty.NORMAL,
                EnumDifficulty.HARD }) {
                world.difficultySetting = d;
                c.setHealth(200);
                c.hurtResistantTime = 0;
                c.removePotionEffect(Potion.poison.id);
                boolean hit = e.attackEntityAsMob(c);
                PotionEffect p = c.getActivePotionEffect(Potion.poison);
                check(
                    "poison_" + d,
                    hit && c.getHealth() == 192
                        && p != null
                        && p.getAmplifier() == 1
                        && p.getDuration() == (d == EnumDifficulty.EASY ? 60 : d == EnumDifficulty.NORMAL ? 200 : 400),
                    "damage8 poisonII");
            }
        } finally {
            world.difficultySetting = difficulty;
        }
        c.setHealth(200);
        c.hurtResistantTime = 0;
        c.removePotionEffect(Potion.poison.id);
        CancelHurt cancel = new CancelHurt(c);
        MinecraftForge.EVENT_BUS.register(cancel);
        try {
            check(
                "cancel_no_poison",
                !e.attackEntityAsMob(c) && c.getHealth() == 200 && !c.isPotionActive(Potion.poison),
                "Forge canceled hurt");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(cancel);
        }
        c.setPosition(x + .5, 181, z + 2.4);
        world.setBlock(x, 181, z + 1, Blocks.stone);
        world.setBlock(x, 182, z + 1, Blocks.stone);
        check("wall_no_bite", !e.attackEntityAsMob(c) && !c.isPotionActive(Potion.poison), "fresh LOS");
        world.setBlockToAir(x, 181, z + 1);
        world.setBlockToAir(x, 182, z + 1);
        c.addPotionEffect(new PotionEffect(Potion.poison.id, 100, 1));
        c.addPotionEffect(new PotionEffect(ModEffects.POISON_RESISTANCE.id, 3600));
        c.onEntityUpdate();
        check(
            "poison_resistance_tick",
            !c.isPotionActive(Potion.poison) && c.isPotionActive(ModEffects.POISON_RESISTANCE),
            "real potion iteration without concurrent modification");
        e.captureDrops = true;
        e.capturedDrops.clear();
        e.dropFewItems(true, 3);
        int legs = 0;
        for (Object o : e.capturedDrops) {
            EntityItem item = (EntityItem) o;
            if (item.getEntityItem()
                .getItem() == ModItems.CENTIPEDE_LEG) legs += item.getEntityItem().stackSize;
        }
        check("leg_loot", legs >= 0 && legs <= 5, "0-2+looting, head only");
        e.capturedDrops.clear();
        e.captureDrops = false;
        check(
            "leggings_stats",
            ModItems.CENTIPEDE_LEGGINGS.getMaxDamage() == 320
                && ((net.minecraft.item.ItemArmor) ModItems.CENTIPEDE_LEGGINGS).damageReduceAmount == 6
                && ModItems.CENTIPEDE_LEGGINGS.getItemEnchantability() == 22,
            "320durability 6armor 22enchant");
        c.setCurrentItemOrArmor(2, new ItemStack(ModItems.CENTIPEDE_LEGGINGS));
        c.isCollidedHorizontally = true;
        c.motionX = .3;
        c.motionZ = -.3;
        c.motionY = -.4;
        c.fallDistance = 5;
        CentipedeEquipmentHandler.tick(c);
        check(
            "climb_contract",
            near(c.motionX, .15) && near(c.motionZ, -.15) && near(c.motionY, .1) && c.fallDistance == 0,
            "clampXZ +.1Y");
        c.setSneaking(true);
        CentipedeEquipmentHandler.tick(c);
        check("climb_sneak_hold", c.motionY == 0, "sneak0");
        c.setSneaking(false);
        brewing();
    }

    private void brewing() {
        FakePlayer player = FakePlayerFactory
            .get(world, new GameProfile(UUID.fromString("6a9f0df4-7126-4900-ae53-5c2027cb6c63"), "CentipedeQA"));
        world.setBlock(x + 12, 181, z, Blocks.brewing_stand);
        TileEntityBrewingStand stand = (TileEntityBrewingStand) world.getTileEntity(x + 12, 181, z);
        check(
            "brewing_slot",
            stand.isItemValidForSlot(0, new ItemStack(ModItems.POISON_BOTTLE))
                && stand.isItemValidForSlot(1, new ItemStack(ModItems.KOMODO_SPIT_BOTTLE))
                && stand.isItemValidForSlot(3, new ItemStack(ModItems.CENTIPEDE_LEG))
                && stand.isItemValidForSlot(3, new ItemStack(ModItems.RATTLESNAKE_RATTLE)),
            "automation acceptance");
        ContainerBrewingStand gui = new ContainerBrewingStand(player.inventory, stand);
        check(
            "brewing_gui",
            gui.getSlot(0)
                .isItemValid(new ItemStack(ModItems.POISON_BOTTLE))
                && gui.getSlot(1)
                    .isItemValid(new ItemStack(ModItems.KOMODO_SPIT_BOTTLE))
                && gui.getSlot(3)
                    .isItemValid(new ItemStack(ModItems.CENTIPEDE_LEG)),
            "actual GUI slots");
        stand.setInventorySlotContents(0, new ItemStack(ModItems.POISON_BOTTLE));
        stand.setInventorySlotContents(1, new ItemStack(ModItems.KOMODO_SPIT_BOTTLE));
        stand.setInventorySlotContents(3, new ItemStack(ModItems.CENTIPEDE_LEG));
        for (int i = 0; i < 405; i++) stand.updateEntity();
        check(
            "stand_brews_bases",
            CentipedeBrewing.duration(stand.getStackInSlot(0)) == 3600
                && CentipedeBrewing.duration(stand.getStackInSlot(1)) == 3600
                && stand.getStackInSlot(3) == null,
            "both base bottles + oneleg");
        stand.setInventorySlotContents(3, new ItemStack(ModItems.KOMODO_SPIT));
        for (int i = 0; i < 405; i++) stand.updateEntity();
        check(
            "stand_extends",
            CentipedeBrewing.duration(stand.getStackInSlot(0)) == 9600
                && CentipedeBrewing.duration(stand.getStackInSlot(1)) == 9600
                && stand.getStackInSlot(3) == null,
            "spit extension");
        stand.setInventorySlotContents(3, new ItemStack(Items.redstone));
        for (int i = 0; i < 405; i++) stand.updateEntity();
        check(
            "protect_custom_potion",
            CentipedeBrewing.duration(stand.getStackInSlot(0)) == 9600 && stand.getStackInSlot(3).stackSize == 1,
            "no invalid redstone conversion");
        stand.setInventorySlotContents(0, new ItemStack(Items.potionitem, 1, 8196));
        stand.setInventorySlotContents(1, null);
        stand.setInventorySlotContents(3, new ItemStack(ModItems.RATTLESNAKE_RATTLE));
        for (int i = 0; i < 405; i++) stand.updateEntity();
        check(
            "rattle_stand_regression",
            stand.getStackInSlot(0)
                .getItem() == ModItems.POISON_BOTTLE && stand.getStackInSlot(3) == null,
            "real poison->essence");
        if (Loader.isModLoaded("etfuturum")) EfrProbe.run(this, player);
        world.setBlockToAir(x + 12, 181, z);
    }

    private static final class EfrProbe {

        static void run(CentipedeQaCommand qa, FakePlayer player) {
            ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand stand = new ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand();
            stand.setWorldObj(qa.world);
            stand.xCoord = qa.x + 12;
            stand.yCoord = 181;
            stand.zCoord = qa.z;
            qa.world.setTileEntity(stand.xCoord, 181, stand.zCoord, stand);
            net.minecraft.inventory.Container gui = new ganymedes01.etfuturum.inventory.ContainerNewBrewingStand(
                player.inventory,
                stand);
            qa.check(
                "efr_gui",
                gui.getSlot(0)
                    .isItemValid(new ItemStack(ModItems.POISON_BOTTLE))
                    && gui.getSlot(3)
                        .isItemValid(new ItemStack(ModItems.CENTIPEDE_LEG)),
                "EFR slots");
            stand.setInventorySlotContents(0, new ItemStack(ModItems.KOMODO_SPIT_BOTTLE));
            stand.setInventorySlotContents(3, new ItemStack(ModItems.CENTIPEDE_LEG));
            stand.setInventorySlotContents(4, new ItemStack(Items.blaze_powder));
            for (int i = 0; i < 405; i++) stand.updateEntity();
            qa.check(
                "efr_brew",
                CentipedeBrewing.duration(stand.getStackInSlot(0)) == 3600 && stand.getStackInSlot(3) == null,
                "fuelled stand");
        }
    }

    private void next(int value) {
        clean();
        prepare();
        stage = value;
        ticks = hits = 0;
        lastHit = -1;
        maxTurn = maxGap = maxMotion = 0;
        cleanParts = true;
        if (stage == 1) {
            mob = centipede(.5, .5);
            victim = cow(.5, 1.5, true);
            mob.setAttackTarget(victim);
        } else if (stage == 2) {
            mob = centipede(.5, -9.5);
            victim = cow(.5, 9.5, true);
            for (int dx = -3; dx <= 3; dx++) for (int dz = 0; dz <= 12; dz++)
                for (int y = 181; y <= 183; y++) world.setBlock(x + dx, y, z + dz, Blocks.stone, 0, 2);
            victim.setPosition(victim.posX, 184, victim.posZ);
            mob.setAttackTarget(victim);
        } else if (stage == 3) {
            mob = centipede(-8.5, -8.5);
            victim = cow(8.5, 8.5, true);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -14; dz <= 4; dz++)
                for (int y = 181; y <= 185; y++) world.setBlock(x + dx, y, z + dz, Blocks.stone, 0, 2);
            mob.setAttackTarget(victim);
        } else if (stage == 4) {
            victim = cow(-.5, .5, false);
            victim.setCurrentItemOrArmor(2, new ItemStack(ModItems.CENTIPEDE_LEGGINGS));
            for (int dz = -2; dz <= 2; dz++)
                for (int y = 181; y <= 192; y++) world.setBlock(x, y, z + dz, Blocks.stone, 0, 2);
        } else {
            finish();
            return;
        }
        if (mob != null) previousYaw = mob.rotationYaw;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (stage == 0 || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (stage <= 3) {
                double turn = Math.abs(MathHelper.wrapAngleTo180_float(mob.rotationYaw - previousYaw));
                maxTurn = Math.max(maxTurn, turn);
                previousYaw = mob.rotationYaw;
                maxMotion = Math.max(maxMotion, Math.sqrt(mob.motionX * mob.motionX + mob.motionZ * mob.motionZ));
                Entity prev = mob;
                for (EntityCaveCentipedePart p : mob.getSegments()) if (p.isActive()) {
                    maxGap = Math.max(maxGap, p.getDistanceToEntity(prev));
                    cleanParts &= Double.isFinite(p.posX) && Double.isFinite(p.posY)
                        && Double.isFinite(p.posZ)
                        && world.func_147461_a(p.boundingBox.contract(.001, .001, .001))
                            .isEmpty();
                    prev = p;
                }
                if (ticks % 40 == 0) MobRewind.LOG.info(
                    "[CentipedeTrace17] stage={} wall={} pos=({},{},{}) yaw={} health={} maxGap={} maxTurn={} motion={}",
                    stage,
                    ticks,
                    mob.posX,
                    mob.posY,
                    mob.posZ,
                    mob.rotationYaw,
                    victim.getHealth(),
                    maxGap,
                    maxTurn,
                    maxMotion);
                if (victim.getHealth() < 200 - hits * 8) {
                    hits++;
                    check(
                        "bite_" + stage + "_" + hits,
                        near(victim.getHealth(), 200 - hits * 8) && (lastHit < 0 || ticks - lastHit >= 20),
                        "tick=" + ticks + " interval=" + (lastHit < 0 ? -1 : ticks - lastHit));
                    lastHit = ticks;
                }
                if (stage == 1 && ticks >= 81) {
                    check("melee_cadence", hits >= 4, "hits=" + hits);
                    next(2);
                } else if (stage > 1 && (hits > 0 || ticks >= 500)) {
                    check("navigation_" + stage, hits > 0, "tick=" + ticks + " posY=" + mob.posY);
                    check(
                        "terrain_parts_" + stage,
                        cleanParts && maxGap < 3.6 && maxMotion < .8 && maxTurn <= 90.01,
                        "clear=" + cleanParts + " gap=" + maxGap + " yaw=" + maxTurn + " motion=" + maxMotion);
                    next(stage + 1);
                }
            } else if (stage == 4) {
                victim.motionX = .2;
                if (ticks == 80) {
                    check("actual_wall_climb", victim.posY > 185, "Y=" + victim.posY);
                    next(5);
                }
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    private void check(String name, boolean pass, String detail) {
        if (pass) passed++;
        else failed++;
        MobRewind.LOG.info("[CentipedeQA] {} {} {}", pass ? "PASS" : "FAIL", name, detail);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .001;
    }

    private void fail(Throwable error) {
        failed++;
        MobRewind.LOG.error("[CentipedeQA] exception", error);
        finish();
    }

    private void finish() {
        stage = 0;
        clean();
        chunks.close();
        MobRewind.LOG.info("[CentipedeQA] COMPLETE passed={} failed={}", passed, failed);
    }

    public static final class CancelHurt {

        private final EntityLivingBase target;

        CancelHurt(EntityLivingBase target) {
            this.target = target;
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent event) {
            if (event.entityLiving == target) event.setCanceled(true);
        }
    }
}
