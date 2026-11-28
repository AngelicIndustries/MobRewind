package industries.angelic.mobrewind.thirdparty;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewind.MobRewind;

/**
 * Original mod jars that Dep Ensurer gets and serves, declared as depensurer.* in gradle.properties. They are never
 * loaded as mods. A dep's id is also the asset namespace it serves.
 */
public final class ThirdPartyAssets {

    private ThirdPartyAssets() {}

    public static boolean has(String dep) {
        return DepEnsurerAPI.isPresent(MobRewind.MODID, dep);
    }

    /** Opens assets/{dep}/{path} in the dep's jar, or null when the dep or the file is missing. */
    public static Reader open(String dep, String path) throws IOException {
        InputStream input = DepEnsurerAPI.open(MobRewind.MODID, dep, "assets/" + dep + "/" + path);
        return input == null ? null : new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
    }
}
