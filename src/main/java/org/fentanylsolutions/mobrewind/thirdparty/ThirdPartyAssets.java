package org.fentanylsolutions.mobrewind.thirdparty;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Side-neutral early bootstrap; the original mod is never added to LaunchClassLoader or Forge's mods folder. */
public final class ThirdPartyAssets {

    private static final Logger LOG = LogManager.getLogger("MobRewind-ThirdParty");
    private static final ThirdPartyAssetImporter IMPORTER = new ThirdPartyAssetImporter(
        Collections.singleton("thalassophobia"));
    private static List<ThirdPartyAssetImporter.Bundle> bundles = Collections.emptyList();
    private static final Set<String> available = new HashSet<>();

    private ThirdPartyAssets() {}

    public static synchronized List<ThirdPartyAssetImporter.Bundle> refresh(File gameDirectory) {
        available.clear();
        try {
            bundles = IMPORTER.scan(gameDirectory.toPath(), message -> LOG.info("[THIRD-PARTY] {}", message));
            for (ThirdPartyAssetImporter.Bundle bundle : bundles) {
                boolean complete = true;
                for (String file : new String[] { "geo/colossoteus.geo.json", "animations/colossoteus.animation.json",
                    "textures/entities/colossoteus.png", "geo/colossoteus_fossil.geo.json",
                    "animations/colossoteus_fossil.animation.json", "textures/entities/colossoteus_fossil.png",
                    "textures/items/sonar_organ.png", "textures/items/colossoteus_fossil.png",
                    "textures/items/raw_fish_meat.png", "sounds.json" }) {
                    if (!Files.isRegularFile(bundle.root.resolve("assets/thalassophobia/" + file))) {
                        LOG.warn(
                            "Original jar lacks required Colossoteus asset {}; optional spawning remains disabled",
                            file);
                        complete = false;
                    }
                }
                if (complete) available.add(bundle.namespace);
            }
        } catch (IOException | RuntimeException failure) {
            LOG.error(
                "Cannot prepare third-party assets in {}. Optional imported assets are unavailable.",
                gameDirectory,
                failure);
            bundles = Collections.emptyList();
        }
        return bundles;
    }

    public static synchronized boolean has(String namespace) {
        return available.contains(namespace);
    }

    /** Resolved imported resource for side-neutral consumers; never loads game classes during core bootstrap. */
    public static synchronized java.nio.file.Path resource(String namespace, String relative) {
        if (!available.contains(namespace)) return null;
        for (ThirdPartyAssetImporter.Bundle bundle : bundles)
            if (bundle.namespace.equals(namespace)) return bundle.root.resolve("assets/" + namespace + "/" + relative);
        return null;
    }
}
