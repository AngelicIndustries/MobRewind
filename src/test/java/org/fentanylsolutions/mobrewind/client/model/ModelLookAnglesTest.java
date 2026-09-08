package org.fentanylsolutions.mobrewind.client.model;

import static org.junit.Assert.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.Test;

import com.github.alexthe666.citadel.client.model.AdvancedModelBox;

public class ModelLookAnglesTest {

    @Test
    public void elephantFullTurnsDoNotTurnItsFaceIntoItsBody() {
        ModelElephant model = new ModelElephant(0);
        for (int turns = -8; turns <= 8; turns++) {
            model.resetToDefaultPose();
            ModelLookAngles.faceTarget(model, turns * 360, 0, 2, model.head);
            assertEquals(0, model.head.rotateAngleY, 1E-6);
            assertEquals(1, model.head.scaleZ, 0);
        }
    }

    @Test
    public void jointCountsAndFractionalDivisorsPreserveAuthoredLookWeights() {
        ModelElephant model = new ModelElephant(0);
        for (float divisor : new float[] { 1, 1.2F, 1.3F, 2 }) for (int count = 1; count <= 2; count++) {
            AdvancedModelBox[] parts = count == 1 ? new AdvancedModelBox[] { model.head }
                : new AdvancedModelBox[] { model.head, model.trunk1 };
            for (int yaw = -170; yaw <= 170; yaw += 10) for (int turns = -4; turns <= 4; turns++) {
                model.resetToDefaultPose();
                for (AdvancedModelBox part : parts) {
                    part.rotateAngleY = .125F;
                    part.rotateAngleX = -.25F;
                }
                ModelLookAngles.faceTarget(model, yaw + turns * 360, 30, divisor, parts);
                for (AdvancedModelBox part : parts) {
                    assertEquals(.125 + Math.toRadians(yaw) / (divisor * count), part.rotateAngleY, 1E-6);
                    assertEquals(-.25 + Math.toRadians(30) / (divisor * count), part.rotateAngleX, 1E-6);
                }
            }
        }
    }

    @Test
    public void crossingZeroUsesShortestLookDifference() {
        assertEquals(-1, ModelLookAngles.yaw(359), 0);
        assertEquals(1, ModelLookAngles.yaw(-359), 0);
        assertEquals(-180, ModelLookAngles.yaw(180), 0);
        assertEquals(-180, ModelLookAngles.yaw(-180), 0);
        assertEquals(-180, ModelLookAngles.yaw(540), 0);
        assertEquals(179, ModelLookAngles.yaw(179), 0);
    }

    @Test
    public void normalizationPrecedesDirectWeightsAndUpsideDownInversion() {
        for (float weight : new float[] { .15F, .35F, .5F, .6F, .9F })
            for (int invert : new int[] { -1, 1 }) for (int turns = -4; turns <= 4; turns++) {
                assertEquals(0, ModelLookAngles.yaw(turns * 360) * weight * invert, 0);
                assertEquals(25 * weight * invert, ModelLookAngles.yaw(25 + turns * 360) * weight * invert, 1E-6);
            }
    }

    @Test
    public void yawCorrectionDoesNotWrapOrClampPitch() {
        ModelElephant model = new ModelElephant(0);
        ModelLookAngles.faceTarget(model, 360, 270, 2, model.head);
        assertEquals(0, model.head.rotateAngleY, 1E-6);
        assertEquals(Math.toRadians(135), model.head.rotateAngleX, 1E-6);
    }

    @Test
    public void modelsCannotSilentlyReturnToUnwrappedSharedLookCalls() throws Exception {
        Pattern rawFaceTarget = Pattern.compile("(?<![\\w.])(?:this\\.)?faceTarget\\(");
        Pattern rawWeightedYaw = Pattern.compile("rotateAngle[XYZ]\\s*\\+=\\s*netHeadYaw\\s*\\*\\s*0\\.\\d");
        Path directory = Paths.get("src/main/java/org/fentanylsolutions/mobrewind/client/model");
        try (Stream<Path> paths = Files.list(directory)) {
            for (Path path : (Iterable<Path>) paths.filter(
                p -> p.toString()
                    .endsWith(".java"))::iterator) {
                if (path.getFileName()
                    .toString()
                    .equals("ModelLookAngles.java")) continue;
                String source = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
                assertFalse(
                    path + " bypasses the wrapped look adapter",
                    rawFaceTarget.matcher(source)
                        .find());
                assertFalse(
                    path + " weights unwrapped head yaw",
                    rawWeightedYaw.matcher(source)
                        .find());
            }
        }
    }
}
