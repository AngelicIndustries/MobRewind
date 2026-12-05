package industries.angelic.mobrewind.common.entity;

/**
 * A mob whose legs follow its own {@code calculateEntityAnimation} from Alex's Mobs rather than vanilla's: how far it
 * went this tick, measured its way and scaled by its gain. Vanilla's gait step at the end of
 * {@code moveEntityWithHeading} uses it instead of the horizontal distance times four.
 */
public interface ModernGait {

    /** The gait's target, capped at 1 afterwards, from this tick's movement. */
    float gaitTarget(double dx, double dy, double dz);
}
