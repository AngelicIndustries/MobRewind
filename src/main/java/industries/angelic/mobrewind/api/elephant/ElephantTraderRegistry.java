package industries.angelic.mobrewind.api.elephant;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.MathHelper;

import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.entity.EntityElephant;
import industries.angelic.mobrewind.config.MobConfig;

/** Call from an exact Wandering Trader provider's fresh-spawn hook, never from generic world/NBT insertion. */
public final class ElephantTraderRegistry {

    private static final List<Provider> PROVIDERS = new CopyOnWriteArrayList<>();

    public interface Provider {

        boolean matches(EntityLiving trader);

        int despawnDelay(EntityLiving trader);
    }

    public static void register(Provider provider) {
        PROVIDERS.add(Objects.requireNonNull(provider));
    }

    public static Provider provider(Entity entity) {
        if (!(entity instanceof EntityLiving)) return null;
        for (Provider p : PROVIDERS) if (p.matches((EntityLiving) entity)) return p;
        return null;
    }

    public static EntityElephant onFreshTraderSpawn(EntityLiving trader) {
        if (trader == null || trader.worldObj.isRemote
            || provider(trader) == null
            || trader.ridingEntity != null
            || trader.getEntityData()
                .getBoolean("MobRewindElephantRolled"))
            return null;
        trader.getEntityData()
            .setBoolean("MobRewindElephantRolled", true);
        if (MobConfig.elephantTraderSpawnChance <= 0 || trader.getRNG()
            .nextFloat() > MobConfig.elephantTraderSpawnChance) return null;
        int x = MathHelper.floor_double(trader.posX), y = MathHelper.floor_double(trader.posY),
            z = MathHelper.floor_double(trader.posZ);
        if (!trader.worldObj.blockExists(x, y, z) || !trader.worldObj.isAirBlock(x, y + 4, z)
            || MobConfig.limitElephantTraderBiomes && SpawnTerrain.biome(trader).temperature < 1) return null;
        EntityElephant elephant = new EntityElephant(trader.worldObj);
        elephant.setLocationAndAngles(trader.posX, trader.posY, trader.posZ, trader.rotationYaw, trader.rotationPitch);
        if (!trader.worldObj.func_147461_a(elephant.boundingBox)
            .isEmpty()) return null;
        elephant.setTrader(true);
        elephant.setChested(true);
        if (!trader.worldObj.spawnEntityInWorld(elephant)) return null;
        trader.mountEntity(elephant);
        elephant.addTraderLoot(trader.getRNG());
        return elephant;
    }

    private ElephantTraderRegistry() {}
}
