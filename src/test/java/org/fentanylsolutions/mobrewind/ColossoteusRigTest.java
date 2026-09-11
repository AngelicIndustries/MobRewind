package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.io.StringReader;

import org.fentanylsolutions.mobrewind.common.entity.ColossoteusRig;
import org.junit.Test;

/** Synthetic geometry only: original assets are never test/source resources. */
public class ColossoteusRigTest {

    private ColossoteusRig fixture() {
        String geo = "{\"format_version\":\"1.12.0\",\"minecraft:geometry\":[{\"description\":{"
            + "\"identifier\":\"geometry.test\",\"texture_width\":16,\"texture_height\":16},\"bones\":["
            + "{\"name\":\"all\",\"pivot\":[0,0,0]},"
            + "{\"name\":\"head\",\"parent\":\"all\",\"pivot\":[0,0,0],\"cubes\":["
            + "{\"origin\":[-1,0,-4],\"size\":[2,2,2],\"uv\":[0,0]}]},"
            + "{\"name\":\"body\",\"parent\":\"all\",\"pivot\":[0,0,0],\"cubes\":["
            + "{\"origin\":[-1,0,0],\"size\":[2,2,8],\"uv\":[0,0]}]}]}]}";
        String anim = "{\"format_version\":\"1.8.0\",\"animations\":{\"animation.colossoteus.idle\":{"
            + "\"animation_length\":2,\"loop\":true,\"bones\":{\"all\":{\"scale\":[3,3,3],"
            + "\"position\":[0,4,0]},\"body\":{\"rotation\":{\"0\":[0,0,0],\"1\":[0,90,0]}}}}}}";
        return new ColossoteusRig(new StringReader(geo), new StringReader(anim));
    }

    @Test
    public void originalScaleAndPositionAffectDamageVolumesWithoutGL() {
        ColossoteusRig rig = fixture();
        double[][] boxes = rig.bounds(rig.sample(0, 0, 0, false), 0);
        assertEquals(-3D / 16, boxes[0][0], .0001);
        assertEquals(3D / 16, boxes[0][3], .0001);
        assertEquals(.26, boxes[0][1], .0001);
        assertEquals(.635, boxes[0][4], .0001);
        assertEquals(.375, boxes[0][2], .0001);
        assertEquals(.75, boxes[0][5], .0001);
        assertEquals(-1.5, boxes[2][2], .0001);
        assertEquals(0, boxes[2][5], .0001);
    }

    @Test
    public void collisionPoseUsesAnimatedHierarchyAndWorldYaw() {
        ColossoteusRig rig = fixture();
        double[][] boxes = rig.bounds(rig.sample(0, 0, 20, false), 0);
        assertEquals(1.5, boxes[2][3] - boxes[2][0], .0001);
        assertEquals(.375, boxes[2][5] - boxes[2][2], .0001);
        double[][] turned = rig.bounds(rig.sample(0, 0, 0, false), 90);
        assertEquals(.75, -turned[0][0], .0001);
        assertEquals(.375, -turned[0][3], .0001);
        assertTrue(Double.isInfinite(boxes[5][0])); // Missing bone is disabled, not a giant fallback hitbox.
    }

    @Test
    public void fractionalTicksActuallyMoveTheAuthoredLimbContinuously() {
        ColossoteusRig rig = fixture();
        float previous = rig.sample(0, 0, 0, false)
            .get("body")
            .get()
            .getRotY();
        for (int frame = 1; frame <= 60; frame++) {
            float rotation = rig.sample(0, 0, frame / 3D, false)
                .get("body")
                .get()
                .getRotY();
            assertTrue(Math.abs(rotation - previous) > .001);
            assertTrue(Math.abs(rotation - previous) < .04);
            previous = rotation;
        }
    }

    @Test
    public void minecraftNoseUpPitchRaisesTheHeadAndLowersTheTrailingBody() {
        ColossoteusRig rig = fixture();
        com.geckolib.animation.state.ModelPose pose = rig.sample(0, 0, 0, false);
        double[][] level = rig.bounds(pose, 0);
        ColossoteusRig.applyPitch(pose, -18);
        double[][] lifted = rig.bounds(pose, 0);
        assertTrue(lifted[0][4] > level[0][4]);
        assertTrue(lifted[2][1] < level[2][1]);
        ColossoteusRig.applyPitch(pose, 18);
        double[][] diving = rig.bounds(pose, 0);
        assertTrue(diving[0][1] < level[0][1]);
        assertTrue(diving[2][4] > level[2][4]);
    }
}
