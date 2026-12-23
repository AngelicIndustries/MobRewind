package industries.angelic.mobrewind.client.model;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.ToLongBiFunction;

import net.minecraft.entity.EntityLiving;
import net.minecraft.util.MathHelper;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

import industries.angelic.behavioral.entity.body.BodyClearance;
import industries.angelic.behavioral.entity.body.BodyPose;
import industries.angelic.behavioral.entity.body.BodyShape;
import industries.angelic.mobrewind.common.entity.EntityCrimsonMosquito;
import industries.angelic.mobrewind.common.entity.EntityFly;
import industries.angelic.mobrewind.common.entity.EntitySugarGlider;
import industries.angelic.mobrewind.common.entity.EntitySunbird;
import industries.angelic.mobrewind.common.entity.EntityTarantulaHawk;
import industries.angelic.mobrewind.common.entity.EntityWarpedMosco;

/** Visual wings only. Test the unmodified animation before blending towards the resting pose. */
final class WingClearance implements BodyShape<EntityLiving> {

    // Renderers share models. Keep interpolation with the animal, never on the model.
    private static final Map<EntityLiving, WingClearance> STATES = new WeakHashMap<>();
    private final ToLongBiFunction<EntityLiving, BodyPose> check = checker();
    private final Matrix4f matrix = new Matrix4f();
    private final Vector3f lo = new Vector3f(), hi = new Vector3f();
    private AdvancedModelBox[] wings;
    private boolean level;
    private int tick = -1;
    private float left, right, previousLeft, previousRight, scale;

    @SuppressWarnings("unchecked")
    private ToLongBiFunction<EntityLiving, BodyPose> checker() {
        try {
            // The published Behavioral snapshot also supports these shapes through BodyClearance.
            return (ToLongBiFunction<EntityLiving, BodyPose>) Class
                .forName("industries.angelic.behavioral.entity.body.FoldingParts")
                .getConstructor(BodyShape.class, int.class)
                .newInstance(this, 7);
        } catch (ClassNotFoundException | NoSuchMethodException oldVersion) {
            return new BodyClearance<>(this, Collections.emptySet())::blocked;
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Cannot create Behavioral wing clearance", ex);
        }
    }

    // Pairs of left and right roots. A second pair, e.g. the Mosco's lower wings, shares each side's state.
    static void apply(EntityLiving mob, float age, float scale, AdvancedModelBox... roots) {
        if (mob.worldObj == null || !mob.worldObj.isRemote
            || mob.noClip
            || mob.ridingEntity != null
            || !mob.isEntityAlive()) return;
        WingClearance state = STATES.computeIfAbsent(mob, key -> new WingClearance());
        if (state.tick != mob.ticksExisted) {
            state.wings = roots;
            state.scale = scale * (mob.isChild() ? .5F : 1);
            try {
                state.update(mob);
            } finally {
                state.wings = null;
            }
        }
        float f = MathHelper.clamp_float(age - mob.ticksExisted, 0, 1);
        for (int i = 0; i < roots.length; i++) {
            int side = (i & 1) == 0 ? 1 : -1;
            float amount = side == 1 ? state.previousLeft + f * (state.left - state.previousLeft)
                : state.previousRight + f * (state.right - state.previousRight);
            if (amount <= 0) continue;
            AdvancedModelBox root = roots[i];
            rest(root, amount);
            // These rigs are spread even at rest. Sweep aft, turning broad membranes edge-on.
            if (mob instanceof EntitySunbird) {
                root.rotateAngleY -= side * 1.46F * amount;
                root.rotateAngleX -= 1.18F * amount;
            } else if (mob instanceof EntitySugarGlider) {
                // The resting membranes still lie flat. Raise both halves together along the flank.
                root.rotateAngleZ -= side * 1.21F * amount;
            } else if (mob instanceof EntityTarantulaHawk) {
                root.rotateAngleY -= side * 1.46F * amount;
                root.rotateAngleX -= 1.32F * amount;
            } else if (mob instanceof EntityWarpedMosco) {
                root.rotateAngleY -= side * 1.31F * amount;
            } else if (mob instanceof EntityCrimsonMosquito || mob instanceof EntityFly) {
                root.rotateAngleY -= side * 1.43F * amount;
                root.rotateAngleX += .55F * amount;
            }
        }
    }

    private void update(EntityLiving mob) {
        long mask = check.applyAsLong(mob, new BodyPose(mob.posX, mob.posY, mob.posZ, mob.renderYawOffset, 0, 0, 0));
        int elapsed = tick < 0 ? 10 : MathHelper.clamp_int(mob.ticksExisted - tick, 1, 10);
        tick = mob.ticksExisted;
        previousLeft = left;
        previousRight = right;
        left = MathHelper.clamp_float(left + elapsed * ((mask & 1) != 0 ? .35F : -.1F), 0, 1);
        right = MathHelper.clamp_float(right + elapsed * ((mask & 2) != 0 ? .35F : -.1F), 0, 1);
        if (elapsed > 1) {
            previousLeft = left;
            previousRight = right;
        }
    }

    private static void rest(AdvancedModelBox bone, float weight) {
        bone.rotationPointX += (bone.defaultPositionX - bone.rotationPointX) * weight;
        bone.rotationPointY += (bone.defaultPositionY - bone.rotationPointY) * weight;
        bone.rotationPointZ += (bone.defaultPositionZ - bone.rotationPointZ) * weight;
        bone.rotateAngleX += (bone.defaultRotationX - bone.rotateAngleX) * weight;
        bone.rotateAngleY += (bone.defaultRotationY - bone.rotateAngleY) * weight;
        bone.rotateAngleZ += (bone.defaultRotationZ - bone.rotateAngleZ) * weight;
        for (BasicModelPart child : bone.childModels) if (child instanceof AdvancedModelBox box) rest(box, weight);
    }

    @Override
    public void parts(EntityLiving mob, BodyPose pose, Parts out) {
        for (int side = 0; side < 2; side++) {
            out.none();
            for (int i = side; i < wings.length; i += 2) project(wings[i], pose, out);
            // A Sunbird takes 31 ticks per stroke. Its raised wing can miss a wall
            // long enough to start reopening, so include its level span too.
            if (mob instanceof EntitySunbird) {
                level = true;
                try {
                    project(wings[side], pose, out);
                } finally {
                    level = false;
                }
            }
        }
    }

    private void project(AdvancedModelBox bone, BodyPose pose, Parts out) {
        if (bone.isHidden || !bone.showModel) return;
        // RendererLivingEntity inverts model Y and Z, with its origin 24 pixels above the feet.
        matrix.rotationY((float) -Math.toRadians(pose.yaw))
            .translate(0, 1.5078125F * scale, 0)
            .scale(scale / 16, -scale / 16, -scale / 16);
        transform(bone, true);
        for (var box : bone.cubeList) {
            // Split the Sunbird's long flight feathers to avoid the empty corners of a banked wing.
            int pieces = Math.max(1, (int) Math.ceil(Math.abs(box.posX2 - box.posX1) / 14));
            float step = (box.posX2 - box.posX1) / pieces;
            for (int i = 0; i < pieces; i++) {
                float x = box.posX1 + i * step;
                matrix.transformAab(x, box.posY1, box.posZ1, x + step, box.posY2, box.posZ2, lo, hi);
                // Give zero-thickness feathers a little clearance too. Ignore the floor on a downstroke.
                if (hi.y > .04F)
                    out.also(lo.x - .04, Math.max(.01, lo.y - .04), lo.z - .04, hi.x + .04, hi.y + .04, hi.z + .04);
            }
        }
        for (BasicModelPart child : bone.childModels)
            if (child instanceof AdvancedModelBox part) project(part, pose, out);
    }

    private void transform(AdvancedModelBox bone, boolean tip) {
        if (bone.getParent() != null) transform(bone.getParent(), false);
        matrix.translate(bone.rotationPointX, bone.rotationPointY, bone.rotationPointZ)
            .rotateZYX(level ? bone.defaultRotationZ : bone.rotateAngleZ, bone.rotateAngleY, bone.rotateAngleX);
        if (tip || bone.scaleChildren) matrix.scale(bone.scaleX, bone.scaleY, bone.scaleZ);
    }
}
