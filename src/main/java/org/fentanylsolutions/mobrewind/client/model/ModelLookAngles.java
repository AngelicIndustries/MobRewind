package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.util.MathHelper;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;

/** Legacy head/body interpolation can supply equivalent headings a whole turn apart. */
public final class ModelLookAngles {

    private ModelLookAngles() {}

    /** Normalize before weighting or dividing an angle, never afterward. Pitch is not periodic look yaw. */
    public static float yaw(float degrees) {
        return MathHelper.wrapAngleTo180_float(degrees);
    }

    /** Keep authored pitch and joint weights; scope the legacy adapter to Mob Rewind's own models. */
    public static void faceTarget(AdvancedEntityModel<?> model, float yaw, float pitch, float divisor,
        AdvancedModelBox... parts) {
        model.faceTarget(yaw(yaw), pitch, divisor, parts);
    }
}
