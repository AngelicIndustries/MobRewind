package industries.angelic.mobrewind.common.effect;

import net.minecraft.potion.Potion;

import industries.angelic.behavioral.entity.PotionSlots;
import industries.angelic.mobrewind.config.MobConfig;

/** Legacy numeric registration for Mob Rewind status effects. */
public final class ModEffects {

    public static Potion ORCAS_MIGHT;
    public static Potion SUNBIRD_BLESSING;
    public static Potion SUNBIRD_CURSE;
    public static Potion POISON_RESISTANCE;
    public static Potion OILED;
    public static Potion BUG_PHEROMONES;
    public static Potion SOULSTEAL;
    public static Potion CLINGING;
    public static Potion ENDER_FLU;
    public static Potion TIGERS_BLESSING;
    public static Potion FEAR;
    public static Potion DEBILITATING_STING;
    public static Potion MOSQUITO_REPELLENT;
    public static Potion FLEET_FOOTED;
    public static Potion EARTHQUAKE;
    public static Potion EXSANGUINATION;

    public static void register() {
        PotionSlots.ensureCapacity(256);
        new PotionSlots("config/mobrewind/mobrewind.cfg")
            .add("mobs.orcasMightPotionId", MobConfig.orcasMightPotionId, 0, 31)
            .add("mobs.sunbirdBlessingPotionId", MobConfig.sunbirdBlessingPotionId, 0, 31)
            .add("mobs.sunbirdCursePotionId", MobConfig.sunbirdCursePotionId, 0, 31)
            .add("mobs.poisonResistancePotionId", MobConfig.poisonResistancePotionId, 1, 255)
            .add("mobs.oiledPotionId", MobConfig.oiledPotionId, 0, 255)
            .add("mobs.bugPheromonesPotionId", MobConfig.bugPheromonesPotionId, 0, 255)
            .add("mobs.soulstealPotionId", MobConfig.soulstealPotionId, 0, 255)
            .add("mobs.clingingPotionId", MobConfig.clingingPotionId, 0, 127)
            .add("mobs.enderFluPotionId", MobConfig.enderFluPotionId, 0, 127)
            .add("mobs.tigersBlessingPotionId", MobConfig.tigersBlessingPotionId, 0, 127)
            .add("mobs.fearPotionId", MobConfig.fearPotionId, 0, 127)
            .add("mobs.debilitatingStingPotionId", MobConfig.debilitatingStingPotionId, 0, 127)
            .add("mobs.fleetFootedPotionId", MobConfig.fleetFootedPotionId, 0, 127)
            .add("mobs.earthquakePotionId", MobConfig.earthquakePotionId, 0, 127)
            .add("mobs.exsanguinationPotionId", MobConfig.exsanguinationPotionId, 0, 127)
            .add("mobs.mosquitoRepellentPotionId", MobConfig.mosquitoRepellentPotionId, 0, 127)
            .check();
        ORCAS_MIGHT = new PotionOrcasMight(MobConfig.orcasMightPotionId);
        SUNBIRD_BLESSING = new PotionSunbird(MobConfig.sunbirdBlessingPotionId, false);
        SUNBIRD_CURSE = new PotionSunbird(MobConfig.sunbirdCursePotionId, true);
        POISON_RESISTANCE = new PotionPoisonResistance(MobConfig.poisonResistancePotionId);
        OILED = new PotionOiled(MobConfig.oiledPotionId);
        BUG_PHEROMONES = new PotionBugPheromones(MobConfig.bugPheromonesPotionId);
        SOULSTEAL = new PotionSoulsteal(MobConfig.soulstealPotionId);
        CLINGING = new PotionClinging(MobConfig.clingingPotionId);
        ENDER_FLU = new PotionEnderFlu(MobConfig.enderFluPotionId);
        TIGERS_BLESSING = new PotionTiger(MobConfig.tigersBlessingPotionId, false);
        FEAR = new PotionTiger(MobConfig.fearPotionId, true);
        DEBILITATING_STING = new PotionDebilitatingSting(MobConfig.debilitatingStingPotionId);
        FLEET_FOOTED = new PotionFleetFooted(MobConfig.fleetFootedPotionId);
        EARTHQUAKE = new PotionEarthquake(MobConfig.earthquakePotionId);
        EXSANGUINATION = new PotionExsanguination(MobConfig.exsanguinationPotionId);
        MOSQUITO_REPELLENT = new PotionMosquitoRepellent(MobConfig.mosquitoRepellentPotionId);
    }

    public static void clearResistedPoison(net.minecraft.entity.EntityLivingBase entity) {
        PotionPoisonResistance.removePoison(entity);
    }

    private ModEffects() {}
}
