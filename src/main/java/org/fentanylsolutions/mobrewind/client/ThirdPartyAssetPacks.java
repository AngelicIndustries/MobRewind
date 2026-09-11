package org.fentanylsolutions.mobrewind.client;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import net.minecraft.client.resources.FolderResourcePack;
import net.minecraft.client.resources.IResourcePack;

import org.fentanylsolutions.mobrewind.thirdparty.ThirdPartyAssetImporter;
import org.fentanylsolutions.mobrewind.thirdparty.ThirdPartyAssets;

/** FolderResourcePack also lets Salamander enumerate geo/animation files during the same reload. */
public final class ThirdPartyAssetPacks {

    private ThirdPartyAssetPacks() {}

    public static void refresh(List<IResourcePack> packs, File gameDirectory) {
        packs.removeIf(pack -> pack instanceof ImportedPack);
        for (ThirdPartyAssetImporter.Bundle bundle : ThirdPartyAssets.refresh(gameDirectory))
            packs.add(new ImportedPack(bundle));
    }

    private static final class ImportedPack extends FolderResourcePack {

        private final ThirdPartyAssetImporter.Bundle bundle;

        ImportedPack(ThirdPartyAssetImporter.Bundle bundle) {
            super(bundle.root.toFile());
            this.bundle = bundle;
        }

        @Override
        public Set<String> getResourceDomains() {
            return Collections.singleton(bundle.namespace);
        }

        @Override
        public String getPackName() {
            return "Mob Rewind imported " + bundle.namespace + " (" + bundle.checksum.substring(0, 12) + ")";
        }
    }
}
