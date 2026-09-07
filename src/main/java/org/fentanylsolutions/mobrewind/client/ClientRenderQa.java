package org.fentanylsolutions.mobrewind.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ScreenShotHelper;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrimsonMosquito;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;
import org.fentanylsolutions.mobrewind.common.entity.EntityEndergrade;
import org.fentanylsolutions.mobrewind.common.entity.EntityFly;
import org.fentanylsolutions.mobrewind.common.entity.EntityGazelle;
import org.fentanylsolutions.mobrewind.common.entity.EntityGorilla;
import org.fentanylsolutions.mobrewind.common.entity.EntityGrizzlyBear;
import org.fentanylsolutions.mobrewind.common.entity.EntityHummingbird;
import org.fentanylsolutions.mobrewind.common.entity.EntityOrca;
import org.fentanylsolutions.mobrewind.common.entity.EntityRattlesnake;
import org.fentanylsolutions.mobrewind.common.entity.EntityRoadrunner;
import org.fentanylsolutions.mobrewind.common.entity.EntitySunbird;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Opt-in real OpenGL smoke fixture. Never spawns server entities or runs in an ordinary client session. */
public final class ClientRenderQa {

    private static final class EggView implements net.minecraft.world.IBlockAccess {

        private final int meta;

        EggView(int meta) {
            this.meta = meta;
        }

        @Override
        public net.minecraft.block.Block getBlock(int x, int y, int z) {
            return org.fentanylsolutions.mobrewind.common.block.ModBlocks.PLATYPUS_EGG;
        }

        @Override
        public net.minecraft.tileentity.TileEntity getTileEntity(int x, int y, int z) {
            return null;
        }

        @Override
        public int getLightBrightnessForSkyBlocks(int x, int y, int z, int minimum) {
            return 0xF000F0;
        }

        @Override
        public int getBlockMetadata(int x, int y, int z) {
            return meta;
        }

        @Override
        public int isBlockProvidingPowerTo(int x, int y, int z, int side) {
            return 0;
        }

        @Override
        public boolean isAirBlock(int x, int y, int z) {
            return false;
        }

        @Override
        public net.minecraft.world.biome.BiomeGenBase getBiomeGenForCoords(int x, int z) {
            return net.minecraft.world.biome.BiomeGenBase.river;
        }

        @Override
        public int getHeight() {
            return 256;
        }

        @Override
        public boolean extendedLevelsInChunkCache() {
            return false;
        }

        @Override
        public boolean isSideSolid(int x, int y, int z, net.minecraftforge.common.util.ForgeDirection side,
            boolean fallback) {
            return false;
        }
    }

    private static boolean completed;

    private boolean connecting, opened;
    private int timeout;

    public static void register() {
        if (MobRewind.isDebugMode() && "1".equals(System.getenv("MOBREWIND_CLIENT_QA"))) FMLCommonHandler.instance()
            .bus()
            .register(new ClientRenderQa());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (opened && !completed && mc.theWorld == null) {
            MobRewind.LOG.error("[ClientRenderQA] FAIL server disconnected during fixture");
            mc.shutdown();
            return;
        }
        if (!connecting && mc.currentScreen instanceof GuiMainMenu) {
            connecting = true;
            cpw.mods.fml.client.FMLClientHandler.instance()
                .connectToServerAtStartup("127.0.0.1", 4204);
        }
        if (connecting && !opened && mc.theWorld != null && mc.thePlayer != null) {
            opened = true;
            mc.displayGuiScreen(new Board());
        }
        if (connecting && !opened && ++timeout > 1200) {
            MobRewind.LOG.error("[ClientRenderQA] FAIL connection timeout");
            mc.shutdown();
        }
    }

    private static final class Board extends GuiScreen {

        private final List<EntityLivingBase> entities = new ArrayList<>();
        private int ticks, renders, errors, lastShot = -1;
        private boolean finished;
        private final CockroachClientQa cockroachAudio = "cockroach".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))
            ? new CockroachClientQa()
            : null;
        private final org.fentanylsolutions.mobrewind.client.render.BananaPeelRenderer peelRenderer = new org.fentanylsolutions.mobrewind.client.render.BananaPeelRenderer();
        private final org.fentanylsolutions.mobrewind.client.render.PlatypusEggRenderer platypusEggRenderer = new org.fentanylsolutions.mobrewind.client.render.PlatypusEggRenderer();
        private org.fentanylsolutions.mobrewind.common.entity.EntityTossedItem rock, dart;

        @Override
        public void initGui() {
            if (!entities.isEmpty()) return;
            entities.add(new EntityGrizzlyBear(mc.theWorld));
            entities.add(new EntityRoadrunner(mc.theWorld));
            entities.add(new EntityBoneSerpent(mc.theWorld));
            entities.add(new EntityGazelle(mc.theWorld));
            entities.add(new EntityCrocodile(mc.theWorld));
            entities.add(new EntityFly(mc.theWorld));
            entities.add(new EntityHummingbird(mc.theWorld));
            entities.add(new EntityOrca(mc.theWorld));
            entities.add(new EntitySunbird(mc.theWorld));
            entities.add(new EntityGorilla(mc.theWorld));
            entities.add(new EntityCrimsonMosquito(mc.theWorld));
            entities.add(new EntityRattlesnake(mc.theWorld));
            entities.add(new EntityEndergrade(mc.theWorld));
            entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityHammerheadShark(mc.theWorld));
            entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityLobster(mc.theWorld));
            entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityKomodoDragon(mc.theWorld));
            entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey(mc.theWorld));
            entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityCaveCentipede(mc.theWorld));
            entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityWarpedToad(mc.theWorld));
            entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityMoose(mc.theWorld));
            entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityMimicube(mc.theWorld));
            org.fentanylsolutions.mobrewind.common.entity.EntityMimicube equippedCube = new org.fentanylsolutions.mobrewind.common.entity.EntityMimicube(
                mc.theWorld);
            equippedCube
                .setCurrentItemOrArmor(0, new net.minecraft.item.ItemStack(net.minecraft.init.Items.diamond_sword));
            equippedCube.setOffhandItem(new net.minecraft.item.ItemStack(net.minecraft.init.Items.apple));
            net.minecraft.item.ItemStack copiedHelmet = new net.minecraft.item.ItemStack(
                net.minecraft.init.Items.diamond_helmet);
            copiedHelmet.addEnchantment(net.minecraft.enchantment.Enchantment.protection, 2);
            equippedCube.setCurrentItemOrArmor(4, copiedHelmet);
            entities.add(equippedCube);
            net.minecraft.entity.monster.EntityZombie helmetFixture = new net.minecraft.entity.monster.EntityZombie(
                mc.theWorld);
            helmetFixture.setCurrentItemOrArmor(
                4,
                new net.minecraft.item.ItemStack(org.fentanylsolutions.mobrewind.common.item.ModItems.MOOSE_HEADGEAR));
            entities.add(helmetFixture);
            for (int variant = 0; variant < 3; variant++) {
                org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon raccoon = new org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon(
                    mc.theWorld);
                raccoon.setCarpetColor(variant == 0 ? -1 : variant == 1 ? 14 : 11);
                if (variant == 2) raccoon.setCustomNameTag("Rigby");
                raccoon.setCurrentItemOrArmor(0, new net.minecraft.item.ItemStack(net.minecraft.init.Items.egg));
                entities.add(raccoon);
            }
            net.minecraft.entity.monster.EntityZombie capFixture = new net.minecraft.entity.monster.EntityZombie(
                mc.theWorld);
            capFixture.setCurrentItemOrArmor(
                4,
                new net.minecraft.item.ItemStack(org.fentanylsolutions.mobrewind.common.item.ModItems.FRONTIER_CAP));
            entities.add(capFixture);
            for (int i = 0; i < 4; i++) {
                org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish fish = new org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish(
                    mc.theWorld);
                fish.setDepressurized(i % 2 == 1);
                fish.setBlobfishScale(i < 2 ? .75F : 1.25F);
                entities.add(fish);
            }
            for (int i = 0; i < 6; i++) {
                org.fentanylsolutions.mobrewind.common.entity.EntitySeal seal = new org.fentanylsolutions.mobrewind.common.entity.EntitySeal(
                    mc.theWorld) {

                    @Override
                    public boolean isInWater() {
                        return ticks >= 120;
                    }
                };
                seal.setArctic(i >= 2 && i <= 3);
                seal.setVariant(i % 2);
                if (i == 4) seal.setCustomNameTag("He Was a brave seal");
                if (i == 5)
                    seal.setCurrentItemOrArmor(0, new net.minecraft.item.ItemStack(net.minecraft.init.Items.diamond));
                entities.add(seal);
            }
            for (int i = 0; i < 4; i++) {
                org.fentanylsolutions.mobrewind.common.entity.EntityCockroach roach = new org.fentanylsolutions.mobrewind.common.entity.EntityCockroach(
                    mc.theWorld);
                roach.setMaracas(i < 2);
                roach.setHeadless(i % 2 == 1);
                entities.add(roach);
            }
            net.minecraft.entity.monster.EntityZombie hatFixture = new net.minecraft.entity.monster.EntityZombie(
                mc.theWorld);
            hatFixture.setCurrentItemOrArmor(
                4,
                new net.minecraft.item.ItemStack(org.fentanylsolutions.mobrewind.common.item.ModItems.SOMBRERO));
            entities.add(hatFixture);
            for (int i = 0; i < 4; i++)
                entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityShoebill(mc.theWorld));
            if ("shoebill".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) entities
                .removeIf(entity -> !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityShoebill));
            if ("soul_vulture".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 6; i++) {
                    org.fentanylsolutions.mobrewind.common.entity.EntitySoulVulture b = new org.fentanylsolutions.mobrewind.common.entity.EntitySoulVulture(
                        mc.theWorld);
                    b.setSoulLevel(i);
                    entities.add(b);
                }
            }
            if ("snow_leopard".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 6; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntitySnowLeopard(mc.theWorld));
            }
            if ("spectre".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 4; i++) {
                    org.fentanylsolutions.mobrewind.common.entity.EntitySpectre s = new org.fentanylsolutions.mobrewind.common.entity.EntitySpectre(
                        mc.theWorld);
                    if (i % 2 == 1) {
                        net.minecraft.entity.passive.EntityCow holder = new net.minecraft.entity.passive.EntityCow(
                            mc.theWorld);
                        holder.setPosition(0, 2, -3);
                        s.setLeashedToEntity(holder, false);
                    }
                    entities.add(s);
                }
            }
            if ("crow".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 6; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityCrow(mc.theWorld));
            }
            if ("mungus".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 8; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityMungus(mc.theWorld));
            }
            if ("warped_mosco".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 8; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityWarpedMosco(mc.theWorld));
            }
            if ("guster".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 6; i++) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityGuster g = new org.fentanylsolutions.mobrewind.common.entity.EntityGuster(
                        mc.theWorld);
                    g.setVariant(i % 3);
                    if (i >= 3) g.setCustomNameTag("Tweester");
                    entities.add(g);
                }
            }
            if ("mantis_shrimp".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 8; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityMantisShrimp(mc.theWorld));
            }
            if ("snapping_turtle".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 6; i++) entities
                    .add(new org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle(mc.theWorld));
                net.minecraft.entity.monster.EntityZombie turtleHelmetFixture = new net.minecraft.entity.monster.EntityZombie(
                    mc.theWorld);
                turtleHelmetFixture.setCurrentItemOrArmor(
                    4,
                    new net.minecraft.item.ItemStack(
                        org.fentanylsolutions.mobrewind.common.item.ModItems.SPIKED_TURTLE_SHELL));
                entities.add(turtleHelmetFixture);
            }
            if ("elephant".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 8; i++) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityElephant elephant = new org.fentanylsolutions.mobrewind.common.entity.EntityElephant(
                        mc.theWorld);
                    elephant.setTusked(i % 2 == 1);
                    elephant.setChested(i >= 2);
                    if (i >= 4) elephant.setCarpetColor(i == 4 ? 0 : i == 5 ? 11 : 14);
                    elephant.setTrader(i == 7);
                    if (i == 2 || i == 3) elephant.setCurrentItemOrArmor(
                        0,
                        new net.minecraft.item.ItemStack(
                            i == 2 ? net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.leaves2)
                                : org.fentanylsolutions.mobrewind.common.item.ModItems.ACACIA_BLOSSOM));
                    entities.add(elephant);
                }
            }
            if ("cockroach".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) entities.removeIf(
                entity -> !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCockroach)
                    && entity != hatFixture);
            if ("blobfish".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) entities
                .removeIf(entity -> !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish));
            if ("seal".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) entities
                .removeIf(entity -> !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntitySeal));
            if ("raccoon".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) entities.removeIf(
                entity -> !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon)
                    && entity != capFixture);
            if ("straddler".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 4; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityStraddler(mc.theWorld));
                for (int i = 0; i < 4; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityStradpole(mc.theWorld));
            }
            if ("platypus".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 8; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus(mc.theWorld));
            }
            if ("tasmanian_devil".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 8; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityTasmanianDevil(mc.theWorld));
            }
            if ("cachalot".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 8; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale(mc.theWorld));
            }
            if ("leafcutter".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 12; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt(mc.theWorld));
            }
            if ("enderiophage".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 12; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage(mc.theWorld));
            }
            if ("bald_eagle".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 12; i++) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle a = new org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle(
                        mc.theWorld);
                    a.setGrowingAge(i >= 10 ? -24000 : 0);
                    a.setCap(i % 2 == 1);
                    entities.add(a);
                }
            }
            if ("tiger".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 12; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityTiger(mc.theWorld));
            }
            if ("tarantula_hawk".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 12; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk(mc.theWorld));
                for (int i = 0; i < 2; i++) {
                    net.minecraft.client.entity.EntityOtherPlayerMP p = new net.minecraft.client.entity.EntityOtherPlayerMP(
                        mc.theWorld,
                        new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "HawkWing" + i));
                    net.minecraft.item.ItemStack wings = new net.minecraft.item.ItemStack(
                        org.fentanylsolutions.mobrewind.common.item.ModItems.TARANTULA_HAWK_ELYTRA);
                    if (i == 1) wings.addEnchantment(net.minecraft.enchantment.Enchantment.unbreaking, 1);
                    p.setCurrentItemOrArmor(3, wings);
                    entities.add(p);
                }
            }
            if ("kangaroo".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 8; i++) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo p = new org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo(
                        mc.theWorld);
                    p.setGrowingAge(i >= 6 ? -24000 : 0);
                    if (i == 1) p.setCustomNameTag("Roger");
                    p.setCurrentItemOrArmor(
                        0,
                        new net.minecraft.item.ItemStack(net.minecraft.init.Items.diamond_sword));
                    p.setLeftHanded(i % 2 == 0);
                    if (i == 2 || i == 3) {
                        net.minecraft.item.ItemStack hat = new net.minecraft.item.ItemStack(
                            i == 2 ? net.minecraft.init.Items.diamond_helmet
                                : org.fentanylsolutions.mobrewind.common.item.ModItems.FEDORA);
                        hat.addEnchantment(net.minecraft.enchantment.Enchantment.protection, 1);
                        p.setCurrentItemOrArmor(4, hat);
                        net.minecraft.item.ItemStack chest = new net.minecraft.item.ItemStack(
                            i == 2 ? net.minecraft.init.Items.diamond_chestplate
                                : net.minecraft.init.Items.leather_chestplate);
                        if (i == 3) ((net.minecraft.item.ItemArmor) chest.getItem()).func_82813_b(chest, 0xCA275E);
                        p.setCurrentItemOrArmor(3, chest);
                    }
                    if (i == 4 || i == 5) {
                        org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo baby = new org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo(
                            mc.theWorld);
                        baby.setGrowingAge(-24000);
                        baby.mountEntity(p);
                    }
                    entities.add(p);
                }
            }
            if ("dropbear".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 8; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityDropBear(mc.theWorld));
            }
            if ("emu".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                entities.clear();
                for (int i = 0; i < 8; i++)
                    entities.add(new org.fentanylsolutions.mobrewind.common.entity.EntityEmu(mc.theWorld));
            }
            rock = new org.fentanylsolutions.mobrewind.common.entity.EntityTossedItem(mc.theWorld);
            dart = new org.fentanylsolutions.mobrewind.common.entity.EntityTossedItem(mc.theWorld);
            dart.setDart(true);
            MobRewind.LOG.info("[ClientRenderQA] START {} renderers, adult/baby/hurt/animated states", entities.size());
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }

        @Override
        public void updateScreen() {
            ticks++;
            if ("soul_vulture".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS")) && ticks % 10 == 0
                && mc.thePlayer != null) {
                net.minecraft.util.Vec3 look = mc.thePlayer.getLookVec();
                for (boolean flame : new boolean[] { false, true }) MobRewind.proxy.spawnSoulVultureParticle(
                    flame,
                    mc.thePlayer.posX + look.xCoord * 2,
                    mc.thePlayer.posY + mc.thePlayer.getEyeHeight() + look.yCoord * 2,
                    mc.thePlayer.posZ + look.zCoord * 2,
                    0,
                    .01,
                    0);
            }
            if (cockroachAudio != null) cockroachAudio.tick(ticks);
            int state = Math.min(2, ticks / 60);
            for (EntityLivingBase entity : entities) {
                entity.ticksExisted = ticks;
                entity.limbSwing = ticks * .6F;
                entity.prevLimbSwingAmount = entity.limbSwingAmount = state == 2 ? 1.5F : .3F;
                entity.hurtTime = state == 2 ? 5 : 0;
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk a = (org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk) entity;
                    int i = entities.indexOf(a);
                    a.setGrowingAge(i >= 10 ? -24000 : 0);
                    a.setNether(i % 2 == 1);
                    a.getDataWatcher()
                        .updateObject(
                            20,
                            (byte) ((i % 2 == 1 ? 2 : 0) | (i == 2 || i == 3 ? 32 : 0) | (i == 8 || i == 9 ? 16 : 0)));
                    a.prevFlyProgress = a.flyProgress = i >= 2 && i < 6 ? 5 : 0;
                    a.prevSitProgress = a.sitProgress = i < 2 ? 5 : 0;
                    a.prevDragProgress = a.dragProgress = i == 6 || i == 7 ? 5 : 0;
                    a.prevDigProgress = a.digProgress = i == 8 || i == 9 ? 5 : 0;
                    a.prevAttackProgress = a.attackProgress = state == 2 ? ticks % 6 : 0;
                    a.setFlyAngle(i % 2 == 0 ? 30 : -30);
                    a.prevFlyAngle = a.getFlyAngle();
                }
                if (entity instanceof net.minecraft.client.entity.EntityOtherPlayerMP
                    && "tarantula_hawk".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS")))
                    entity.setSneaking(state == 1);
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityTiger) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityTiger a = (org.fentanylsolutions.mobrewind.common.entity.EntityTiger) entity;
                    int i = entities.indexOf(a);
                    a.setGrowingAge(i >= 10 ? -24000 : 0);
                    a.setWhite(i % 2 == 1);
                    a.setSleeping(i == 2 || i == 3);
                    a.setSitting(i == 4 || i == 5);
                    a.prevSleepProgress = a.sleepProgress = a.isSleeping() ? 5 : 0;
                    a.prevSitProgress = a.sitProgress = a.isSitting() ? 5 : 0;
                    a.prevHoldProgress = a.holdProgress = i == 6 || i == 7 ? 5 : 0;
                    a.setStealth(i == 8 || i == 9);
                    a.prevStealthProgress = a.stealthProgress = a.isStealth() ? (state == 0 ? 5 : 10) : 0;
                    a.setRunning(state == 2);
                    a.setRemainingPersistentAngerTime(state == 1 ? 100 : 0);
                    a.setAnimation(
                        state == 2 ? a.ANIMATION_LEAP
                            : i < 2 ? (i == 0 ? a.ANIMATION_PAW_L : a.ANIMATION_PAW_R) : a.NO_ANIMATION);
                    a.setAnimationTick(ticks % 15);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle a = (org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle) entity;
                    int index = entities.indexOf(a);
                    a.setGrowingAge(index >= 10 ? -24000 : 0);
                    a.setFlying(index >= 2 && index < 10);
                    a.prevFlyProgress = a.flyProgress = a.isFlying() ? 5 : 0;
                    a.prevSitProgress = a.sitProgress = index < 2 ? 5 : 0;
                    a.prevTackleProgress = a.tackleProgress = index == 4 || index == 5 ? 5 : 0;
                    a.prevSwoopProgress = a.swoopProgress = index == 6 || index == 7 ? 5 : 0;
                    a.prevAttackProgress = a.attackProgress = index == 8 || index == 9 ? ticks % 6 : 0;
                    a.prevBirdPitch = a.birdPitch = index == 6 ? 35 : index == 7 ? -35 : 0;
                    a.prevFlapAmount = a.flapAmount = 1;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage p = (org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage) entity;
                    int index = entities.indexOf(p);
                    p.setVariant(index % 3);
                    p.setMissingEye(index % 2 == 1);
                    p.setFlying(index >= 3 && index < 8);
                    p.prevFlyProgress = p.flyProgress = p.isFlying() ? 5 : 0;
                    p.prevPhagePitch = p.isFlying() ? -89 : 0;
                    p.setPhagePitch(p.prevPhagePitch);
                    p.setPhageScale(index == 6 || index == 7 ? .2F : 1);
                    p.prevEnderiophageScale = p.getPhageScale();
                    p.getDataWatcher()
                        .updateObject(24, index >= 8 ? 12345 : -1);
                    p.getDataWatcher()
                        .updateObject(25, index % 4);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt ant = (org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt) entity;
                    int index = entities.indexOf(ant);
                    ant.setQueen(index < 4);
                    ant.setGrowingAge(index == 2 || index == 3 || index >= 10 ? -24000 : 0);
                    ant.setLeaf(index >= 4);
                    ant.getDataWatcher()
                        .updateObject(22, index % 2 == 1 ? 100 : 0);
                    ant.setAttachment(
                        net.minecraftforge.common.util.ForgeDirection
                            .getOrientation(index >= 4 && index < 10 ? index - 4 : 0));
                    ant.prevAttachChangeProgress = ant.attachChangeProgress = 0;
                    ant.setAnimation(org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt.ANIMATION_BITE);
                    ant.setAnimationTick(ticks % 13);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale p = (org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale) entity;
                    int i = entities.indexOf(p);
                    p.setGrowingAge(i >= 6 ? -24000 : 0);
                    p.setAlbino(i % 2 == 1);
                    p.setSleeping(i == 2 || i == 3);
                    p.setBeached(i == 4 || i == 5);
                    p.prevSleepProgress = p.sleepProgress = p.isSleeping() ? 10 : 0;
                    p.prevBeachedProgress = p.beachedProgress = p.isBeached() ? 10 : 0;
                    p.prevChargingProgress = p.chargeProgress = state == 2 ? 10 : 0;
                    p.updateParts();
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo p = (org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo) entity;
                    int i = entities.indexOf(p);
                    p.setAnimation(p.getAnimations()[i % 4]);
                    p.setAnimationTick(
                        ticks % p.getAnimation()
                            .getDuration());
                    p.prevSitProgress = p.sitProgress = i == 5 || state == 1 ? 5 : 0;
                    p.prevStandProgress = p.standProgress = i == 4 || state == 2 ? 5 : 0;
                    p.prevPouchProgress = p.pouchProgress = i == 4 || i == 5 ? 5 : 0;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityTasmanianDevil) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityTasmanianDevil p = (org.fentanylsolutions.mobrewind.common.entity.EntityTasmanianDevil) entity;
                    int i = entities.indexOf(p), pose = i % 4;
                    p.setGrowingAge(i >= 4 ? -24000 : 0);
                    p.setAnimation(
                        pose == 0 ? p.ANIMATION_ATTACK
                            : pose == 1 ? p.ANIMATION_HOWL
                                : com.github.alexthe666.citadel.animation.IAnimatedEntity.NO_ANIMATION);
                    p.setAnimationTick(pose == 0 ? ticks % 8 : pose == 1 ? state == 1 ? 35 : 10 : 0);
                    p.setSitting(pose == 1 || pose == 2);
                    p.setBasking(pose == 3);
                    p.prevSitProgress = p.sitProgress = p.isSitting() ? 5 : 0;
                    p.prevBaskProgress = p.baskProgress = p.isBasking() ? 5 : 0;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityDropBear) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityDropBear bear = (org.fentanylsolutions.mobrewind.common.entity.EntityDropBear) entity;
                    int i = entities.indexOf(bear);
                    bear.setUpsideDown(i >= 4);
                    bear.prevUpsideDownProgress = bear.upsideDownProgress = i >= 4 ? 5 : 0;
                    bear.fallRotation = i % 2 == 0;
                    bear.setAnimation(bear.getAnimations()[i % 4]);
                    bear.setAnimationTick(
                        ticks % bear.getAnimation()
                            .getDuration());
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus p = (org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus) entity;
                    int i = entities.indexOf(p);
                    p.setCustomNameTag(i % 2 == 0 ? "Ordinary" : "Perry");
                    p.setFedora(i >= 4);
                    p.prevInWaterProgress = p.inWaterProgress = i % 4 == 0 ? 0 : 5;
                    p.prevDigProgress = p.digProgress = i % 4 == 3 ? 5 : 0;
                    p.setSensing(i % 4 == 2);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityEmu) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityEmu m = (org.fentanylsolutions.mobrewind.common.entity.EntityEmu) entity;
                    int i = entities.indexOf(m);
                    m.setVariant(i % 3);
                    m.setGrowingAge(i >= 5 ? -24000 : 0);
                    com.github.alexthe666.citadel.animation.Animation a = m.getAnimations()[i % 5];
                    m.setAnimation(a);
                    m.setAnimationTick(ticks % a.getDuration());
                    m.prevLimbSwingAmount = m.limbSwingAmount = state == 0 ? 0 : state == 1 ? .3F : .8F;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityStraddler) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityStraddler m = (org.fentanylsolutions.mobrewind.common.entity.EntityStraddler) entity;
                    m.setAnimation(org.fentanylsolutions.mobrewind.common.entity.EntityStraddler.ANIMATION_LAUNCH);
                    m.setAnimationTick((ticks + entities.indexOf(m) * 7) % 30);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityStradpole) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityStradpole p = (org.fentanylsolutions.mobrewind.common.entity.EntityStradpole) entity;
                    p.swimPitch = p.prevSwimPitch = (entities.indexOf(p) - 5) * 20;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityWarpedMosco) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityWarpedMosco m = (org.fentanylsolutions.mobrewind.common.entity.EntityWarpedMosco) entity;
                    int i = entities.indexOf(m);
                    m.prevLeftFlyProgress = m.flyLeftProgress = i == 6 ? 5 : 0;
                    m.prevFlyRightProgress = m.flyRightProgress = i == 7 ? 5 : 0;
                    m.setAnimation(
                        i > 0 && i < 6 ? m.getAnimations()[i - 1]
                            : org.fentanylsolutions.mobrewind.common.entity.EntityWarpedMosco.NO_ANIMATION);
                    if (i > 0 && i < 6) m.setAnimationTick(
                        ticks % m.getAnimation()
                            .getDuration());
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityMantisShrimp) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityMantisShrimp m = (org.fentanylsolutions.mobrewind.common.entity.EntityMantisShrimp) entity;
                    int i = entities.indexOf(m);
                    m.setVariant(i % 4);
                    m.setGrowingAge(i >= 6 ? -24000 : 0);
                    m.setLeftHanded(i % 2 == 1);
                    m.prevInWaterProgress = m.inWaterProgress = i % 2 == 0 ? 5 : 0;
                    m.prevPunchProgress = m.punchProgress = i == 3 || state == 1 ? 2 : 0;
                    m.setCurrentItemOrArmor(
                        0,
                        i % 4 == 0 ? null
                            : i % 4 == 1 ? new net.minecraft.item.ItemStack(net.minecraft.init.Items.water_bucket)
                                : i % 4 == 2 ? new net.minecraft.item.ItemStack(net.minecraft.init.Blocks.cobblestone)
                                    : new net.minecraft.item.ItemStack(
                                        org.fentanylsolutions.mobrewind.common.item.ModItems.SHRIMP_FRIED_RICE));
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityMungus) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityMungus m = (org.fentanylsolutions.mobrewind.common.entity.EntityMungus) entity;
                    int i = entities.indexOf(m);
                    m.setMushroom(
                        org.fentanylsolutions.mobrewind.api.mungus.MungusRegistry.fromBlock(
                            i % 2 == 0 ? net.minecraft.init.Blocks.red_mushroom
                                : net.minecraft.init.Blocks.brown_mushroom,
                            0));
                    m.setMushroomCount(Math.min(5, i));
                    m.setGrowingAge(i == 5 ? -24000 : 0);
                    if (i == 6) m.setCustomNameTag("drip");
                    m.setBeamTarget(i == 7 ? new net.minecraft.util.ChunkCoordinates(-1, 0, 0) : null);
                    m.swellProgress = m.prevSwellProgress = i == 4 ? 8 : 0;
                    m.deathTime = i == 3 && state == 2 ? 12 : 0;
                    m.setAltOrder(i == 1);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle t = (org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle) entity;
                    int i = entities.indexOf(t);
                    t.setMoss(i == 0 ? 0 : i == 1 ? 3 : 10);
                    t.setGrowingAge(i == 5 ? -24000 : 0);
                    t.prevOpenMouthProgress = t.openMouthProgress = i == 3 ? 5 : 0;
                    t.prevAttackProgress = t.attackProgress = i == 4 ? 5 : 0;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCrow) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityCrow c = (org.fentanylsolutions.mobrewind.common.entity.EntityCrow) entity;
                    int i = entities.indexOf(c);
                    c.setGrowingAge(i == 5 ? -24000 : 0);
                    c.setSitting(i == 2);
                    c.setFlying(i == 1);
                    c.prevFlyProgress = c.flyProgress = i == 1 ? 5 : 0;
                    c.prevSitProgress = c.sitProgress = i == 2 ? 5 : 0;
                    c.prevAttackProgress = c.attackProgress = i == 3 ? 5 : 0;
                    c.setCurrentItemOrArmor(
                        0,
                        i >= 4 ? new net.minecraft.item.ItemStack(net.minecraft.init.Items.pumpkin_seeds) : null);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntitySpectre) {
                    org.fentanylsolutions.mobrewind.common.entity.EntitySpectre s = (org.fentanylsolutions.mobrewind.common.entity.EntitySpectre) entity;
                    s.prevBirdPitch = s.birdPitch = state == 0 ? 0 : state == 1 ? -25 : 25;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntitySnowLeopard) {
                    org.fentanylsolutions.mobrewind.common.entity.EntitySnowLeopard c = (org.fentanylsolutions.mobrewind.common.entity.EntitySnowLeopard) entity;
                    int i = entities.indexOf(c);
                    c.setSitting(i == 1);
                    c.setSleeping(i == 2);
                    c.setSlSneaking(i == 3);
                    c.setTackling(i == 4);
                    c.prevSitProgress = c.sitProgress = i == 1 ? 5 : 0;
                    c.prevSleepProgress = c.sleepProgress = i == 2 ? 5 : 0;
                    c.prevSneakProgress = c.sneakProgress = i == 3 ? 5 : 0;
                    c.prevTackleProgress = c.tackleProgress = i == 4 ? 3 : 0;
                    c.setAnimation(
                        i == 5 ? (state == 2 ? c.ANIMATION_ATTACK_L : c.ANIMATION_ATTACK_R) : c.NO_ANIMATION);
                    c.setAnimationTick(ticks % 13);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntitySoulVulture) {
                    org.fentanylsolutions.mobrewind.common.entity.EntitySoulVulture b = (org.fentanylsolutions.mobrewind.common.entity.EntitySoulVulture) entity;
                    int i = entities.indexOf(b);
                    b.setFlying(i % 3 != 0);
                    b.setTackling(i % 3 == 2);
                    b.prevFlyProgress = b.flyProgress = b.isFlying() ? 5 : 0;
                    b.prevTackleProgress = b.tackleProgress = b.isTackling() ? 5 : 0;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityElephant) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityElephant e = (org.fentanylsolutions.mobrewind.common.entity.EntityElephant) entity;
                    int i = entities.indexOf(e);
                    e.setAnimation(i == 0 ? e.NO_ANIMATION : e.getAnimations()[(i - 1) % 7]);
                    e.setAnimationTick(
                        i == 0 ? 0
                            : ticks % e.getAnimation()
                                .getDuration());
                    e.prevSitProgress = e.sitProgress = state == 2 && i == 0 ? 5 : 0;
                    e.prevStandProgress = e.standProgress = state == 2 && i == 1 ? 5 : 0;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityShoebill) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityShoebill bird = (org.fentanylsolutions.mobrewind.common.entity.EntityShoebill) entity;
                    int pose = entities.indexOf(entity) % 4;
                    bird.setFlying(pose == 3);
                    bird.flyProgress = bird.prevFlyProgress = pose == 3 ? 5 : 0;
                    bird.setAnimation(
                        pose == 0 ? bird.NO_ANIMATION
                            : pose == 1 ? bird.ANIMATION_FISH
                                : pose == 2 ? bird.ANIMATION_BEAKSHAKE : bird.ANIMATION_ATTACK);
                    bird.setAnimationTick(pose == 1 ? ticks % 40 : ticks % 20);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCockroach) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityCockroach r = (org.fentanylsolutions.mobrewind.common.entity.EntityCockroach) entity;
                    r.setDancing(state != 0);
                    r.danceProgress = r.prevDanceProgress = state == 0 ? 0 : 5;
                    r.setWingFlapTicks(state == 0 ? 15 : 0);
                    r.prevLimbSwingAmount = r.limbSwingAmount = state == 0 ? .3F : 0;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntitySeal) {
                    org.fentanylsolutions.mobrewind.common.entity.EntitySeal seal = (org.fentanylsolutions.mobrewind.common.entity.EntitySeal) entity;
                    seal.baskProgress = seal.prevBaskProgress = state == 0 ? 5 : 0;
                    seal.digProgress = seal.prevDigProgress = state == 2 ? 5 : 0;
                    seal.bobbingProgress = seal.prevBobbingProgress = state == 1 ? 5 : 0;
                    seal.hurtTime = state == 2 && seal.getVariant() == 1 ? 5 : 0;
                    seal.prevLimbSwingAmount = seal.limbSwingAmount = state == 2 ? 0 : .3F;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish f = (org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish) entity;
                    f.prevSquishFactor = f.squishFactor;
                    f.squishFactor = (float) Math.sin(ticks * .2) * .3F;
                    f.onGround = state == 1;
                    f.prevRotationPitch = f.rotationPitch = state == 0 ? 0 : state == 1 ? -30 : 30;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon r = (org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon) entity;
                    r.prevWashProgress = r.washProgress = state == 1 ? 5 : 0;
                    r.prevBegProgress = r.begProgress = state == 0 ? 5 : 0;
                    r.prevSitProgress = r.sitProgress = state == 2 ? 5 : 0;
                    r.setAnimation(
                        state == 2 ? org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon.ANIMATION_ATTACK
                            : com.github.alexthe666.citadel.animation.IAnimatedEntity.NO_ANIMATION);
                    r.setAnimationTick(ticks % 12);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityMimicube) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityMimicube m = (org.fentanylsolutions.mobrewind.common.entity.EntityMimicube) entity;
                    m.prevSquishFactor = m.squishFactor;
                    m.squishFactor = (float) Math.sin(ticks * .2) * .3F;
                    m.prevAttackProgress = m.attackProgress;
                    m.attackProgress = state == 2 ? (ticks % 6) * .5F : 0;
                    m.prevLeftSwapProgress = m.leftSwapProgress;
                    m.prevRightSwapProgress = m.rightSwapProgress;
                    m.prevHelmetSwapProgress = m.helmetSwapProgress;
                    m.leftSwapProgress = m.rightSwapProgress = m.helmetSwapProgress = state == 1 ? (ticks % 11) * .5F
                        : 0;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCaveCentipede) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityCaveCentipede head = (org.fentanylsolutions.mobrewind.common.entity.EntityCaveCentipede) entity;
                    head.setSegmentCount(5 + state);
                    head.rotationYaw = -60;
                    head.updateSegments();
                }
                if (entity instanceof EntityAgeable
                    && !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk)
                    && !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityTiger)
                    && !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle)
                    && !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage)
                    && !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt)
                    && !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale)
                    && !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo)
                    && !(entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityTasmanianDevil))
                    ((EntityAgeable) entity).setGrowingAge(state == 1 ? -24000 : 0);
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityMoose) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityMoose m = (org.fentanylsolutions.mobrewind.common.entity.EntityMoose) entity;
                    m.setSnowy(state != 0);
                    m.setAntlered(state != 2);
                    m.setAnimation(state == 2 ? m.ANIMATION_ATTACK : m.ANIMATION_EAT_GRASS);
                    m.setAnimationTick(
                        ticks % m.getAnimation()
                            .getDuration());
                    m.jostleProgress = m.prevJostleProgress = state == 0 ? 5 : 0;
                    m.setJostleAngle((float) Math.sin(ticks * .1) * 20);
                    m.prevJostleAngle = m.getJostleAngle();
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityWarpedToad) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityWarpedToad t = (org.fentanylsolutions.mobrewind.common.entity.EntityWarpedToad) entity;
                    t.setCustomNameTag(state == 1 ? "pepe" : "");
                    t.blinkProgress = t.prevBlinkProgress = ticks % 50 > 42 ? 5 : 0;
                    t.attackProgress = t.prevAttackProgress = state == 2 ? ticks % 13 * .4F : 0;
                    t.setTongueLength(5);
                    t.sitProgress = t.prevSitProgress = state == 0 ? 5 : 0;
                    t.swimProgress = t.prevSwimProgress = state == 1 ? 5 : 0;
                    t.jumpProgress = t.prevJumpProgress = state == 2 ? 4 : 0;
                }
                if (entity instanceof EntityCrimsonMosquito) {
                    EntityCrimsonMosquito mosquito = (EntityCrimsonMosquito) entity;
                    mosquito.setFlying(state != 0);
                    mosquito.setBloodLevel(state + 2);
                    mosquito.setFromFly(state == 1);
                }
                if (entity instanceof EntityRattlesnake) {
                    EntityRattlesnake snake = (EntityRattlesnake) entity;
                    snake.setCurled(state == 1);
                    snake.setRattling(state == 1);
                    snake.prevCurlProgress = snake.curlProgress = state == 1 ? 5 : 0;
                    if (state == 2) {
                        snake.setAnimation(EntityRattlesnake.ANIMATION_BITE);
                        snake.setAnimationTick(ticks % 20);
                    }
                }
                if (entity instanceof EntityEndergrade) {
                    EntityEndergrade endergrade = (EntityEndergrade) entity;
                    endergrade.setCustomNameTag("EndergradeTraceRenderQa");
                    endergrade.setSaddled(state != 0);
                    endergrade.prevBiteProgress = endergrade.biteProgress = state == 2 ? 5 : 0;
                    endergrade.prevTartigradePitch = endergrade.tartigradePitch;
                    endergrade.tartigradePitch = EntityEndergrade
                        .approachFlightPitch(endergrade.tartigradePitch, state == 0 ? 0 : state == 1 ? 2.7 : -2.7);
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey monkey = (org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey) entity;
                    monkey.setVariant(Math.min(3, ticks / 45));
                    monkey.setDart(state != 0);
                    monkey.setAnimation(
                        state == 0
                            ? org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey.ANIMATION_HEADTILT
                            : state == 1
                                ? org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey.ANIMATION_THROW
                                : org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey.ANIMATION_SCRATCH);
                    monkey.setAnimationTick(ticks % 12);
                    monkey.prevSitProgress = monkey.sitProgress = state == 2 ? 10 : 0;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityKomodoDragon) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityKomodoDragon dragon = (org.fentanylsolutions.mobrewind.common.entity.EntityKomodoDragon) entity;
                    dragon.setSaddled(state != 0);
                    dragon.setCustomNameTag(state == 2 ? "Coda" : "Komodo");
                    dragon.setJostling(state == 2);
                    dragon.setJostleAngle((ticks % 20) - 10);
                    dragon.prevJostleAngle = dragon.getJostleAngle();
                    dragon.prevJostleProgress = dragon.jostleProgress = state == 2 ? 5 : 0;
                    dragon.prevSitProgress = dragon.sitProgress = state == 1 ? 5 : 0;
                }
                if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityLobster) {
                    org.fentanylsolutions.mobrewind.common.entity.EntityLobster lobster = (org.fentanylsolutions.mobrewind.common.entity.EntityLobster) entity;
                    lobster.setVariant(Math.min(5, ticks / 30));
                    lobster.prevAttackProgress = lobster.attackProgress = state == 2 ? 5 : 0;
                }
            }
            if (ticks >= 185 && !finished) {
                finished = true;
                completed = true;
                if ("soul_vulture".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) MobRewind.LOG.info(
                    "[SoulVultureClientQA] sprites={} spawned={} particleDraws={}",
                    org.fentanylsolutions.mobrewind.client.particle.SoulVultureParticles.debugSprites(),
                    org.fentanylsolutions.mobrewind.client.particle.SoulVultureParticles.debugSpawned(),
                    org.fentanylsolutions.mobrewind.client.particle.SoulVultureParticles.debugDraws());
                MobRewind.LOG.info(
                    "[ClientRenderQA] COMPLETE renderCalls={} errors={} states=3 mobs={}",
                    renders,
                    errors,
                    entities.size());
                mc.theWorld.sendQuittingDisconnectingPacket();
                mc.loadWorld(null);
                mc.shutdown();
            }
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            if (finished) return;
            // The first joined-world frame can precede RenderManager's context initialization.
            if (net.minecraft.client.renderer.entity.RenderManager.instance.renderEngine == null) return;
            drawRect(0, 0, width, height, 0xFF20252C);
            drawCenteredString(
                fontRendererObj,
                "Mob Rewind renderer smoke QA / state " + Math.min(2, ticks / 60),
                width / 2,
                5,
                0xFFFFFF);
            for (int i = 0; i < entities.size(); i++) {
                EntityLivingBase entity = entities.get(i);
                int cellX = (i % 4) * width / 4 + width / 8;
                int rows = (entities.size() + 5) / 4;
                int cellY = 30 + (i / 4 + 1) * (height - 40) / rows;
                while (GL11.glGetError() != GL11.GL_NO_ERROR) { /* drain unrelated HUD errors */ }
                try {
                    int scale = (int) Math.min(
                        System.getenv("MOBREWIND_CLIENT_QA_FOCUS") != null ? 100 : 28,
                        (height - 40) / (float) rows / Math.max(2, entity.height * 2));
                    if (entity instanceof EntityOrca || entity instanceof EntityBoneSerpent)
                        scale = Math.min(scale, 12);
                    if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale) {
                        scale = Math.min(scale, 3);
                        if (((org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale) entity).isSleeping())
                            cellY -= 25;
                    }
                    if (entity instanceof EntitySunbird) scale = Math.min(scale, 6);
                    if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntitySpectre)
                        scale = Math.min(scale, 16);
                    if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntitySeal)
                        scale = Math.min(scale, 35);
                    if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCockroach)
                        scale = Math.min(scale, 40);
                    if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCaveCentipede)
                        scale = Math.min(scale, 8);
                    GuiInventory.func_147046_a(cellX, cellY - 17, scale, 35, -8, entity);
                    renders++;
                    int error = GL11.glGetError();
                    if (error != GL11.GL_NO_ERROR) {
                        errors++;
                        if (errors < 10) MobRewind.LOG.error(
                            "[ClientRenderQA] GL error={} mob={}",
                            error,
                            entity.getClass()
                                .getSimpleName());
                    }
                } catch (Throwable error) {
                    errors++;
                    if (errors < 10) MobRewind.LOG.error(
                        "[ClientRenderQA] render failed " + entity.getClass()
                            .getSimpleName(),
                        error);
                }
                drawCenteredString(
                    fontRendererObj,
                    entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntitySeal ? "Seal"
                        : entity.getClass()
                            .getSimpleName()
                            .replace("Entity", ""),
                    cellX,
                    cellY - 10,
                    0xFFFFFF);
            }
            drawSupportingContent(partialTicks);
            int shot = ticks / 60;
            if (ticks % 60 >= 35 && shot != lastShot && shot < 3) {
                lastShot = shot;
                MobRewind.LOG.info(
                    "[ClientRenderQA] screenshot {}",
                    ScreenShotHelper
                        .saveScreenshot(
                            mc.mcDataDir,
                            "mobrewind-render-qa-" + shot + ".png",
                            mc.displayWidth,
                            mc.displayHeight,
                            mc.getFramebuffer())
                        .getUnformattedText());
            }
        }

        private void drawSupportingContent(float partial) {
            int rows = (entities.size() + 5) / 4;
            for (int n = 0; n < 2; n++) {
                int i = entities.size() + n, cx = (i % 4) * width / 4 + width / 8,
                    cy = 30 + (i / 4 + 1) * (height - 40) / rows;
                while (GL11.glGetError() != GL11.GL_NO_ERROR) {}
                com.geckolib.renderer.base.GlStateSnapshot state = com.geckolib.renderer.base.GlStateSnapshot.capture();
                GL11.glPushMatrix();
                try {
                    GL11.glTranslatef(cx, cy - 25, 80);
                    GL11.glScalef(20, -20, 20);
                    GL11.glRotatef(25, 1, 0, 0);
                    GL11.glRotatef(35, 0, 1, 0);
                    net.minecraft.client.renderer.RenderHelper.enableStandardItemLighting();
                    if ("bald_eagle".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                        net.minecraft.item.ItemStack glove = new net.minecraft.item.ItemStack(
                            org.fentanylsolutions.mobrewind.common.item.ModItems.FALCONRY_GLOVE);
                        new org.fentanylsolutions.mobrewind.client.render.FalconryGloveRenderer().renderItem(
                            n == 0 ? net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON
                                : net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED,
                            glove);
                    } else if ("enderiophage".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                        if (n == 0) {
                            mc.getTextureManager()
                                .bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
                            new net.minecraft.client.renderer.RenderBlocks()
                                .renderBlockAsItem(org.fentanylsolutions.mobrewind.common.block.ModBlocks.CAPSID, 0, 1);
                            org.fentanylsolutions.mobrewind.common.block.TileEntityCapsid tile = new org.fentanylsolutions.mobrewind.common.block.TileEntityCapsid();
                            tile.setWorldObj(mc.theWorld);
                            tile.setInventorySlotContents(
                                0,
                                new net.minecraft.item.ItemStack(net.minecraft.init.Items.ender_eye));
                            tile.ticksExisted = ticks;
                            tile.prevFloatUpProgress = tile.floatUpProgress = ticks % 40 / 40F;
                            tile.vibratingThisTick = ticks >= 120;
                            new org.fentanylsolutions.mobrewind.client.render.RenderCapsid()
                                .renderTileEntityAt(tile, -.5, -.5, -.5, 0);
                        } else {
                            net.minecraft.client.renderer.entity.RenderItem renderer = new net.minecraft.client.renderer.entity.RenderItem();
                            renderer.setRenderManager(net.minecraft.client.renderer.entity.RenderManager.instance);
                            net.minecraft.entity.item.EntityItem item = new net.minecraft.entity.item.EntityItem(
                                mc.theWorld,
                                0,
                                0,
                                0,
                                new net.minecraft.item.ItemStack(
                                    org.fentanylsolutions.mobrewind.common.item.ModItems.ENDERIOPHAGE_ROCKET));
                            renderer.doRender(item, 0, 0, 0, 0, 0);
                        }
                    } else if ("leafcutter".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                        mc.getTextureManager()
                            .bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
                        new net.minecraft.client.renderer.RenderBlocks().renderBlockAsItem(
                            n == 0 ? org.fentanylsolutions.mobrewind.common.block.ModBlocks.LEAFCUTTER_ANTHILL
                                : org.fentanylsolutions.mobrewind.common.block.ModBlocks.LEAFCUTTER_ANT_CHAMBER,
                            n == 0 ? 0 : ticks / 30 % 6,
                            1);
                    } else if ("platypus".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                        if (n == 0) {
                            org.fentanylsolutions.mobrewind.client.render.PlatypusEggRenderer eggs = platypusEggRenderer;
                            mc.getTextureManager()
                                .bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
                            for (int j = 0; j < 4; j++) {
                                GL11.glPushMatrix();
                                try {
                                    GL11.glTranslated((j % 2 - .5) * 1.4 - .5, j / 2 * .6, -.5);
                                    net.minecraft.world.IBlockAccess view = new EggView(
                                        Math.min(2, ticks / 60) * 4 + j);
                                    net.minecraft.client.renderer.Tessellator.instance.startDrawingQuads();
                                    eggs.renderWorldBlock(
                                        view,
                                        0,
                                        0,
                                        0,
                                        org.fentanylsolutions.mobrewind.common.block.ModBlocks.PLATYPUS_EGG,
                                        eggs.getRenderId(),
                                        new net.minecraft.client.renderer.RenderBlocks(view));
                                    net.minecraft.client.renderer.Tessellator.instance.draw();
                                    renders++;
                                } finally {
                                    GL11.glPopMatrix();
                                }
                            }
                            mc.getTextureManager()
                                .bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationItemsTexture);
                            GL11.glDisable(GL11.GL_LIGHTING);
                            GL11.glDisable(GL11.GL_CULL_FACE);
                            GL11.glPushMatrix();
                            try {
                                GL11.glTranslatef(1.2F, 1.3F, 0);
                                GL11.glScalef(12, 12, 12);
                                org.fentanylsolutions.mobrewind.client.particle.PlatypusParticles.Sense fx = new org.fentanylsolutions.mobrewind.client.particle.PlatypusParticles.Sense(
                                    mc.theWorld,
                                    net.minecraft.client.particle.EntityFX.interpPosX,
                                    net.minecraft.client.particle.EntityFX.interpPosY,
                                    net.minecraft.client.particle.EntityFX.interpPosZ,
                                    .03,
                                    .02);
                                for (int j = 0; j < ticks % 3; j++) fx.onUpdate();
                                net.minecraft.client.renderer.Tessellator.instance.startDrawingQuads();
                                fx.renderParticle(net.minecraft.client.renderer.Tessellator.instance, 0, 1, 1, 0, 0, 0);
                                net.minecraft.client.renderer.Tessellator.instance.draw();
                            } finally {
                                GL11.glPopMatrix();
                            }
                        } else {
                            net.minecraft.client.entity.EntityOtherPlayerMP wearer = new net.minecraft.client.entity.EntityOtherPlayerMP(
                                mc.theWorld,
                                new com.mojang.authlib.GameProfile(
                                    java.util.UUID.fromString("7315d280-89ae-4f87-9fba-d755a81ba65e"),
                                    "FedoraQa"));
                            wearer.setCurrentItemOrArmor(
                                4,
                                new net.minecraft.item.ItemStack(
                                    org.fentanylsolutions.mobrewind.common.item.ModItems.FEDORA));
                            net.minecraft.client.renderer.entity.RenderManager.instance.getEntityRenderObject(wearer)
                                .doRender(wearer, 0, 0, 0, 0, partial);
                        }
                    } else if ("emu".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                        if (n == 0) {
                            org.fentanylsolutions.mobrewind.common.entity.EntityEmuEgg egg = new org.fentanylsolutions.mobrewind.common.entity.EntityEmuEgg(
                                mc.theWorld);
                            net.minecraft.client.renderer.entity.RenderManager.instance.getEntityRenderObject(egg)
                                .doRender(egg, 0, 0, 0, 0, partial);
                        } else {
                            net.minecraft.client.entity.EntityOtherPlayerMP wearer = new net.minecraft.client.entity.EntityOtherPlayerMP(
                                mc.theWorld,
                                new com.mojang.authlib.GameProfile(
                                    java.util.UUID.fromString("9b6cb1c9-17b6-4397-b202-35c2f80f65c1"),
                                    "EmuArmorQa"));
                            wearer.setCurrentItemOrArmor(
                                2,
                                new net.minecraft.item.ItemStack(
                                    org.fentanylsolutions.mobrewind.common.item.ModItems.EMU_LEGGINGS));
                            net.minecraft.client.renderer.entity.RenderManager.instance.getEntityRenderObject(wearer)
                                .doRender(wearer, 0, 0, 0, 0, partial);
                        }
                    } else if ("straddler".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                        if (n == 0) {
                            org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard board = new org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard(
                                mc.theWorld);
                            board.ticksExisted = ticks;
                            board.setDefaultColor(ticks < 60);
                            board.setColor(ticks < 120 ? 0xB02E26 : 0x3C44AA);
                            board.prevBoardRot = (float) Math.sin(ticks * .07) * 25;
                            board.setBoardRot(board.prevBoardRot);
                            net.minecraft.client.renderer.entity.RenderManager.instance.getEntityRenderObject(board)
                                .doRender(board, 0, 0, 0, 0, partial);
                        } else {
                            mc.getTextureManager()
                                .bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
                            new net.minecraft.client.renderer.RenderBlocks().renderBlockAsItem(
                                org.fentanylsolutions.mobrewind.common.block.ModBlocks.STRADDLITE_BLOCK,
                                0,
                                1);
                        }
                    } else if ("warped_mosco".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                        org.fentanylsolutions.mobrewind.common.entity.EntityHemolymph shot = new org.fentanylsolutions.mobrewind.common.entity.EntityHemolymph(
                            mc.theWorld);
                        net.minecraft.client.renderer.entity.RenderManager.instance.getEntityRenderObject(shot)
                            .doRender(shot, 0, 0, 0, 0, partial);
                    } else if ("guster".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                        if (n == 0) {
                            org.fentanylsolutions.mobrewind.common.entity.EntityGust gust = new org.fentanylsolutions.mobrewind.common.entity.EntityGust(
                                mc.theWorld);
                            org.fentanylsolutions.mobrewind.common.entity.EntitySandShot sand = new org.fentanylsolutions.mobrewind.common.entity.EntitySandShot(
                                mc.theWorld);
                            gust.ticksExisted = sand.ticksExisted = ticks;
                            sand.setVariant(Math.min(2, ticks / 60));
                            net.minecraft.client.renderer.entity.RenderManager.instance.getEntityRenderObject(gust)
                                .doRender(gust, -.6, 0, 0, 0, partial);
                            net.minecraft.client.renderer.entity.RenderManager.instance.getEntityRenderObject(sand)
                                .doRender(sand, .8, 0, 0, 0, partial);
                        } else {
                            mc.getTextureManager()
                                .bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
                            new net.minecraft.client.renderer.RenderBlocks().renderBlockAsItem(
                                org.fentanylsolutions.mobrewind.common.block.ModBlocks.GUSTMAKER,
                                (ticks / 30 % 6) | (ticks / 60 % 2 * 8),
                                1);
                        }
                    } else if (n == 0) {
                        rock.ticksExisted = dart.ticksExisted = ticks;
                        net.minecraft.client.renderer.entity.RenderManager.instance.getEntityRenderObject(rock)
                            .doRender(rock, -.6, 0, 0, 0, partial);
                        net.minecraft.client.renderer.entity.RenderManager.instance.getEntityRenderObject(dart)
                            .doRender(dart, .6, 0, 0, 0, partial);
                    } else {
                        int bx = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.posX),
                            by = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.posY),
                            bz = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.posZ);
                        mc.getTextureManager()
                            .bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
                        GL11.glTranslated(-bx - .5, -by, -bz - .5);
                        net.minecraft.client.renderer.Tessellator.instance.startDrawingQuads();
                        peelRenderer.renderWorldBlock(
                            mc.theWorld,
                            bx,
                            by,
                            bz,
                            org.fentanylsolutions.mobrewind.common.block.ModBlocks.BANANA_PEEL,
                            peelRenderer.getRenderId(),
                            new net.minecraft.client.renderer.RenderBlocks(mc.theWorld));
                        net.minecraft.client.renderer.Tessellator.instance.draw();
                    }
                    renders++;
                    int error = GL11.glGetError();
                    if (error != GL11.GL_NO_ERROR) {
                        errors++;
                        MobRewind.LOG.error("[ClientRenderQA] ancillary GL error={} fixture={}", error, n);
                    }
                } catch (Throwable t) {
                    errors++;
                    if (errors < 10) MobRewind.LOG.error("[ClientRenderQA] ancillary fixture=" + n, t);
                } finally {
                    GL11.glPopMatrix();
                    state.restore();
                }
                drawCenteredString(
                    fontRendererObj,
                    "bald_eagle".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))
                        ? (n == 0 ? "Glove / First person" : "Glove / Equipped")
                        : "enderiophage".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))
                            ? (n == 0 ? "Capsid / rising eye" : "Phage rocket")
                            : "leafcutter".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))
                                ? (n == 0 ? "Anthill / Colony" : "Chamber / Fungus")
                                : "platypus".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))
                                    ? (n == 0 ? "Eggs / Sense" : "Fedora / Bucket")
                                    : "emu".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))
                                        ? (n == 0 ? "Egg / Food" : "Leggings / Pattern")
                                        : "straddler".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))
                                            ? (n == 0 ? "Straddleboard / dye" : "Straddlite / lava bucket")
                                            : "warped_mosco".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))
                                                ? (n == 0 ? "Hemolymph / Full blaster" : "Empty blaster / Sac")
                                                : "guster".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))
                                                    ? (n == 0 ? "Gust / Sand Shot" : "Gustmaker")
                                                    : n == 0 ? "Rock / Ancient Dart" : "Banana Peel",
                    cx,
                    cy - 10,
                    0xFFFFFF);
                if ("warped_mosco".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                    com.geckolib.renderer.base.GlStateSnapshot itemState = com.geckolib.renderer.base.GlStateSnapshot
                        .capture();
                    try {
                        net.minecraft.item.ItemStack gun = new net.minecraft.item.ItemStack(
                            org.fentanylsolutions.mobrewind.common.item.ModItems.HEMOLYMPH_BLASTER,
                            1,
                            n == 0 ? 0 : 149);
                        net.minecraft.client.renderer.entity.RenderItem items = new net.minecraft.client.renderer.entity.RenderItem();
                        GL11.glPushMatrix();
                        try {
                            GL11.glTranslatef(cx - 45, cy - 64, 0);
                            GL11.glScalef(3, 3, 3);
                            items.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), gun, 0, 0);
                        } finally {
                            GL11.glPopMatrix();
                        }
                        items.renderItemAndEffectIntoGUI(
                            fontRendererObj,
                            mc.getTextureManager(),
                            new net.minecraft.item.ItemStack(
                                org.fentanylsolutions.mobrewind.common.item.ModItems.HEMOLYMPH_SAC),
                            cx + 30,
                            cy - 50);
                        renders += 2;
                        if (GL11.glGetError() != GL11.GL_NO_ERROR) {
                            errors++;
                            MobRewind.LOG.error("[ClientRenderQA] Mosco item GL error");
                        }
                    } catch (Throwable t) {
                        errors++;
                        if (errors < 10) MobRewind.LOG.error("[ClientRenderQA] Mosco item", t);
                    } finally {
                        itemState.restore();
                    }
                }
                if ("platypus".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                    com.geckolib.renderer.base.GlStateSnapshot platypusIcons = com.geckolib.renderer.base.GlStateSnapshot
                        .capture();
                    try {
                        net.minecraft.client.renderer.entity.RenderItem renderer = new net.minecraft.client.renderer.entity.RenderItem();
                        net.minecraft.item.Item[] items = n == 0
                            ? new net.minecraft.item.Item[] {
                                net.minecraft.item.Item.getItemFromBlock(
                                    org.fentanylsolutions.mobrewind.common.block.ModBlocks.PLATYPUS_EGG),
                                org.fentanylsolutions.mobrewind.common.item.ModItems.MAGGOT }
                            : new net.minecraft.item.Item[] {
                                org.fentanylsolutions.mobrewind.common.item.ModItems.FEDORA,
                                org.fentanylsolutions.mobrewind.common.item.ModItems.PLATYPUS_BUCKET };
                        for (int j = 0; j < items.length; j++) {
                            renderer.renderItemAndEffectIntoGUI(
                                fontRendererObj,
                                mc.getTextureManager(),
                                new net.minecraft.item.ItemStack(items[j]),
                                cx - 20 + j * 24,
                                cy - 70);
                            renders++;
                        }
                        if (GL11.glGetError() != GL11.GL_NO_ERROR) {
                            errors++;
                            MobRewind.LOG.error("[ClientRenderQA] Platypus item GL error");
                        }
                    } catch (Throwable t) {
                        errors++;
                        MobRewind.LOG.error("[ClientRenderQA] Platypus item", t);
                    } finally {
                        platypusIcons.restore();
                    }
                }
                if ("emu".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                    com.geckolib.renderer.base.GlStateSnapshot icons = com.geckolib.renderer.base.GlStateSnapshot
                        .capture();
                    try {
                        net.minecraft.client.renderer.entity.RenderItem renderer = new net.minecraft.client.renderer.entity.RenderItem();
                        net.minecraft.item.Item[] values = n == 0
                            ? new net.minecraft.item.Item[] {
                                org.fentanylsolutions.mobrewind.common.item.ModItems.EMU_EGG,
                                org.fentanylsolutions.mobrewind.common.item.ModItems.BOILED_EMU_EGG,
                                org.fentanylsolutions.mobrewind.common.item.ModItems.EMU_FEATHER }
                            : new net.minecraft.item.Item[] {
                                org.fentanylsolutions.mobrewind.common.item.ModItems.EMU_LEGGINGS,
                                org.fentanylsolutions.mobrewind.common.item.ModItems.EMU_BANNER_PATTERN,
                                org.fentanylsolutions.mobrewind.common.item.ModItems.KANGAROO_HIDE };
                        for (int j = 0; j < values.length; j++) {
                            renderer.renderItemAndEffectIntoGUI(
                                fontRendererObj,
                                mc.getTextureManager(),
                                new net.minecraft.item.ItemStack(values[j]),
                                cx - 30 + j * 20,
                                cy - 70);
                            renders++;
                        }
                        if (n == 1 && cpw.mods.fml.common.Loader.isModLoaded("etfuturum")
                            && ganymedes01.etfuturum.ModBlocks.BANNER.isEnabled()) {
                            net.minecraft.item.ItemStack banner = new net.minecraft.item.ItemStack(
                                ganymedes01.etfuturum.ModBlocks.BANNER.get());
                            net.minecraft.nbt.NBTTagCompound root = new net.minecraft.nbt.NBTTagCompound(),
                                tag = new net.minecraft.nbt.NBTTagCompound(),
                                pattern = new net.minecraft.nbt.NBTTagCompound();
                            net.minecraft.nbt.NBTTagList patterns = new net.minecraft.nbt.NBTTagList();
                            pattern.setString("Pattern", "mrau1");
                            pattern.setInteger("Color", ticks < 120 ? 14 : 11);
                            patterns.appendTag(pattern);
                            tag.setInteger("Base", 0);
                            tag.setTag("Patterns", patterns);
                            root.setTag("BlockEntityTag", tag);
                            banner.setTagCompound(root);
                            renderer.renderItemAndEffectIntoGUI(
                                fontRendererObj,
                                mc.getTextureManager(),
                                banner,
                                cx + 42,
                                cy - 45);
                            renders++;
                        }
                        if (GL11.glGetError() != GL11.GL_NO_ERROR) {
                            errors++;
                            MobRewind.LOG.error("[ClientRenderQA] Emu GUI GL error");
                        }
                    } catch (Throwable t) {
                        errors++;
                        if (errors < 10) MobRewind.LOG.error("[ClientRenderQA] Emu supporting items", t);
                    } finally {
                        icons.restore();
                    }
                }
                if (n == 1 && "guster".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                    com.geckolib.renderer.base.GlStateSnapshot icons = com.geckolib.renderer.base.GlStateSnapshot
                        .capture();
                    try {
                        net.minecraft.client.renderer.entity.RenderItem itemRenderer = new net.minecraft.client.renderer.entity.RenderItem();
                        itemRenderer.renderItemAndEffectIntoGUI(
                            fontRendererObj,
                            mc.getTextureManager(),
                            new net.minecraft.item.ItemStack(
                                org.fentanylsolutions.mobrewind.common.item.ModItems.POCKET_SAND),
                            cx - 42,
                            cy - 40);
                        itemRenderer.renderItemAndEffectIntoGUI(
                            fontRendererObj,
                            mc.getTextureManager(),
                            new net.minecraft.item.ItemStack(
                                org.fentanylsolutions.mobrewind.common.item.ModItems.GUSTER_EYE),
                            cx + 28,
                            cy - 40);
                        renders += 2;
                        if (GL11.glGetError() != GL11.GL_NO_ERROR) {
                            errors++;
                            MobRewind.LOG.error("[ClientRenderQA] Guster item GUI GL error");
                        }
                    } catch (Throwable t) {
                        errors++;
                        if (errors < 10) MobRewind.LOG.error("[ClientRenderQA] Guster item GUI", t);
                    } finally {
                        icons.restore();
                    }
                }
                if ("straddler".equals(System.getenv("MOBREWIND_CLIENT_QA_FOCUS"))) {
                    com.geckolib.renderer.base.GlStateSnapshot icons = com.geckolib.renderer.base.GlStateSnapshot
                        .capture();
                    try {
                        net.minecraft.item.ItemStack icon = new net.minecraft.item.ItemStack(
                            n == 0 ? org.fentanylsolutions.mobrewind.common.item.ModItems.STRADDLEBOARD
                                : org.fentanylsolutions.mobrewind.common.item.ModItems.STRADPOLE_BUCKET);
                        if (n == 0 && ticks >= 60) org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard
                            .setColor(icon, ticks < 120 ? 0xB02E26 : 0x3C44AA);
                        net.minecraft.client.renderer.entity.RenderItem itemRenderer = new net.minecraft.client.renderer.entity.RenderItem();
                        itemRenderer.renderItemAndEffectIntoGUI(
                            fontRendererObj,
                            mc.getTextureManager(),
                            icon,
                            cx + 38,
                            cy - 45);
                        renders++;
                        if (GL11.glGetError() != GL11.GL_NO_ERROR) {
                            errors++;
                            MobRewind.LOG.error("[ClientRenderQA] Straddler item GL error");
                        }
                    } catch (Throwable t) {
                        errors++;
                        MobRewind.LOG.error("[ClientRenderQA] Straddler item", t);
                    } finally {
                        icons.restore();
                    }
                }
            }
        }
    }
}
