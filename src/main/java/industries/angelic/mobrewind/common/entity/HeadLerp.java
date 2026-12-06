package industries.angelic.mobrewind.common.entity;

/** A client mob that eases its head to the yaw the server sent over three ticks, as modern's {@code lerpHeadTo}. */
public interface HeadLerp {

    void mobrewind$lerpHeadTo(float yaw);
}
