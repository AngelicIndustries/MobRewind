package industries.angelic.mobrewind.common.effect;

import net.minecraft.potion.Potion;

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
        int mightId = MobConfig.orcasMightPotionId;
        int blessingId = MobConfig.sunbirdBlessingPotionId;
        int curseId = MobConfig.sunbirdCursePotionId;
        validateDistinct(mightId, blessingId, curseId);
        validateSlot("Orca's Might", mightId);
        validateSlot("Sunbird's Blessing", blessingId);
        validateSlot("Sunbird's Curse", curseId);
        int poisonId = MobConfig.poisonResistancePotionId;
        if (poisonId == mightId || poisonId == blessingId || poisonId == curseId)
            throw new IllegalStateException("Mob Rewind potion IDs must be distinct");
        validateSlot("Poison Resistance", poisonId);
        int oiledId = MobConfig.oiledPotionId;
        if (oiledId == mightId || oiledId == blessingId || oiledId == curseId || oiledId == poisonId)
            throw new IllegalStateException("Mob Rewind potion IDs must be distinct");
        validateSlot("Oiled", oiledId);
        int bugId = MobConfig.bugPheromonesPotionId;
        if (bugId == mightId || bugId == blessingId || bugId == curseId || bugId == poisonId || bugId == oiledId)
            throw new IllegalStateException("Mob Rewind potion IDs must be distinct");
        validateSlot("Bug Pheromones", bugId);
        int soulId = MobConfig.soulstealPotionId;
        if (soulId == mightId || soulId == blessingId
            || soulId == curseId
            || soulId == poisonId
            || soulId == oiledId
            || soulId == bugId) throw new IllegalStateException("Mob Rewind potion IDs must be distinct");
        validateSlot("Soulsteal", soulId);
        ORCAS_MIGHT = new PotionOrcasMight(mightId);
        SUNBIRD_BLESSING = new PotionSunbird(blessingId, false);
        SUNBIRD_CURSE = new PotionSunbird(curseId, true);
        POISON_RESISTANCE = new PotionPoisonResistance(poisonId);
        OILED = new PotionOiled(oiledId);
        BUG_PHEROMONES = new PotionBugPheromones(bugId);
        SOULSTEAL = new PotionSoulsteal(soulId);
        validateSlot("Clinging", MobConfig.clingingPotionId);
        CLINGING = new PotionClinging(MobConfig.clingingPotionId);
        validateSlot("Ender Flu", MobConfig.enderFluPotionId);
        ENDER_FLU = new PotionEnderFlu(MobConfig.enderFluPotionId);
        validateSlot("Tiger's Blessing", MobConfig.tigersBlessingPotionId);
        TIGERS_BLESSING = new PotionTiger(MobConfig.tigersBlessingPotionId, false);
        validateSlot("Fear", MobConfig.fearPotionId);
        FEAR = new PotionTiger(MobConfig.fearPotionId, true);
        validateSlot("Debilitating Sting", MobConfig.debilitatingStingPotionId);
        DEBILITATING_STING = new PotionDebilitatingSting(MobConfig.debilitatingStingPotionId);
        validateSlot("Fleet Footed", MobConfig.fleetFootedPotionId);
        FLEET_FOOTED = new PotionFleetFooted(MobConfig.fleetFootedPotionId);
        validateSlot("Earthquake", MobConfig.earthquakePotionId);
        EARTHQUAKE = new PotionEarthquake(MobConfig.earthquakePotionId);
        validateSlot("Exsanguination", MobConfig.exsanguinationPotionId);
        EXSANGUINATION = new PotionExsanguination(MobConfig.exsanguinationPotionId);
        validateSlot("Mosquito Repellent", MobConfig.mosquitoRepellentPotionId);
        MOSQUITO_REPELLENT = new PotionMosquitoRepellent(MobConfig.mosquitoRepellentPotionId);
    }

    public static void clearResistedPoison(net.minecraft.entity.EntityLivingBase entity) {
        PotionPoisonResistance.removePoison(entity);
    }

    private static void validateSlot(String name, int id) {
        if (id < 0 || id >= Potion.potionTypes.length) {
            throw new IllegalStateException(
                name + " potion ID "
                    + id
                    + " is outside the available 0-"
                    + (Potion.potionTypes.length - 1)
                    + " range");
        }
        if (Potion.potionTypes[id] != null) {
            throw new IllegalStateException(
                name + " potion ID " + id + " is already occupied by " + Potion.potionTypes[id].getName());
        }
    }

    private static void validateDistinct(int mightId, int blessingId, int curseId) {
        if (mightId == blessingId || mightId == curseId || blessingId == curseId)
            throw new IllegalStateException("Mob Rewind potion IDs must be distinct");
    }

    private ModEffects() {}
}
