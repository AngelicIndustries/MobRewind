/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.model;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The two exact upstream item models, baked once; no texture-sheet-as-sprite fallback. */
public final class BloodSprayerGeometry {

    public static final BloodSprayerGeometry FULL = load("blood_sprayer");
    public static final BloodSprayerGeometry EMPTY = load("blood_sprayer_empty");
    // JSON faces are top-left, bottom-left, bottom-right, top-right, looking from outside.
    public final List<Face> faces = new ArrayList<>();

    private static BloodSprayerGeometry load(String name) {
        String path = "/assets/mobrewind/models/item/" + name + ".json";
        try (InputStream stream = BloodSprayerGeometry.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing " + path);
            JsonObject json = new JsonParser().parse(new InputStreamReader(stream, StandardCharsets.UTF_8))
                .getAsJsonObject();
            BloodSprayerGeometry model = new BloodSprayerGeometry();
            for (JsonElement element : json.getAsJsonArray("elements")) {
                JsonObject box = element.getAsJsonObject();
                float[] from = numbers(box.getAsJsonArray("from")), to = numbers(box.getAsJsonArray("to"));
                float x = from[0], y = from[1], z = from[2], X = to[0], Y = to[1], Z = to[2];
                if (box.getAsJsonObject("rotation")
                    .get("angle")
                    .getAsFloat() != 0) throw new IllegalStateException("Rotated sprayer element");
                float[][] vertices = { { X, Y, z, X, y, z, x, y, z, x, Y, z }, { X, Y, Z, X, y, Z, X, y, z, X, Y, z },
                    { x, Y, Z, x, y, Z, X, y, Z, X, Y, Z }, { x, Y, z, x, y, z, x, y, Z, x, Y, Z },
                    { x, Y, z, x, Y, Z, X, Y, Z, X, Y, z }, { x, y, Z, x, y, z, X, y, z, X, y, Z } };
                String[] directions = { "north", "east", "south", "west", "up", "down" };
                float[][] normals = { { 0, 0, -1 }, { 1, 0, 0 }, { 0, 0, 1 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 } };
                for (int i = 0; i < directions.length; i++) {
                    float[] uv = numbers(
                        box.getAsJsonObject("faces")
                            .getAsJsonObject(directions[i])
                            .getAsJsonArray("uv"));
                    model.faces.add(new Face(vertices[i], normals[i], uv));
                }
            }
            return model;
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot load " + path, exception);
        }
    }

    private static float[] numbers(JsonArray array) {
        float[] values = new float[array.size()];
        for (int i = 0; i < values.length; i++) values[i] = array.get(i)
            .getAsFloat();
        return values;
    }

    public static final class Face {

        public final float[] positions, normal, uv;

        private Face(float[] positions, float[] normal, float[] uv) {
            this.positions = positions;
            this.normal = normal;
            this.uv = uv;
        }
    }
}
