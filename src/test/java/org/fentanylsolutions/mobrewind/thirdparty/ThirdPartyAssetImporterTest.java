package org.fentanylsolutions.mobrewind.thirdparty;

import static org.junit.Assert.*;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class ThirdPartyAssetImporterTest {

    @Rule
    public TemporaryFolder temporary = new TemporaryFolder();
    private final ThirdPartyAssetImporter importer = new ThirdPartyAssetImporter(
        Collections.singleton("thalassophobia"));
    private final List<String> logs = new ArrayList<>();
    private static final String ASSETS = "assets/thalassophobia/";

    private Path game() {
        return temporary.getRoot()
            .toPath();
    }

    private Path jar(String name, String... pairs) throws Exception {
        Path directory = game().resolve("third-party/mods");
        Files.createDirectories(directory);
        Path jar = directory.resolve(name);
        try (OutputStream file = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(file)) {
            for (int i = 0; i < pairs.length; i += 2) {
                zip.putNextEntry(new ZipEntry(pairs[i]));
                zip.write(pairs[i + 1].getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return jar;
    }

    private List<ThirdPartyAssetImporter.Bundle> scan() throws Exception {
        return importer.scan(game(), logs::add);
    }

    private String read(Path file) throws Exception {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    @Test
    public void emptyInstallCreatesRuntimeFoldersWithoutRequiringAnyOriginal() throws Exception {
        assertTrue(scan().isEmpty());
        assertTrue(Files.isDirectory(game().resolve("third-party/mods")));
        assertTrue(Files.isDirectory(game().resolve("third-party/assets")));
    }

    @Test
    public void importsAssetCategoriesButNeverClassesDataOrForeignNamespaces() throws Exception {
        Path original = jar(
            "original.jar",
            ASSETS + "geo/a.geo.json",
            "{}",
            ASSETS + "animations/a.animation.json",
            "{}",
            ASSETS + "models/item/a.json",
            "{}",
            ASSETS + "sounds.json",
            "{}",
            ASSETS + "sounds/a.ogg",
            "audio",
            ASSETS + "textures/entities/a.png",
            "pixels",
            ASSETS + "textures/entities/a.png.mcmeta",
            "{}",
            ASSETS + "lang/en_us.json",
            "{\"key\":\"value\"}",
            "danger/Entrypoint.class",
            "never execute",
            "META-INF/services/loader",
            "never load",
            "data/thalassophobia/recipes/a.json",
            "{}",
            "assets/minecraft/textures/a.png",
            "no override",
            "assets/unrelated/sounds/a.ogg",
            "unrelated");
        ThirdPartyAssetImporter.Bundle bundle = scan().get(0);
        assertEquals(ThirdPartyAssetImporter.sha256(original), bundle.checksum);
        assertEquals(
            game().resolve("third-party/assets/thalassophobia")
                .resolve(bundle.checksum),
            bundle.root);
        assertFalse(bundle.reused);
        for (String file : Arrays.asList(
            "geo/a.geo.json",
            "animations/a.animation.json",
            "models/item/a.json",
            "sounds.json",
            "sounds/a.ogg",
            "textures/entities/a.png",
            "textures/entities/a.png.mcmeta",
            "lang/en_us.json",
            "lang/en_US.lang")) assertTrue(file, Files.isRegularFile(bundle.root.resolve(ASSETS + file)));
        assertFalse(Files.exists(bundle.root.resolve("danger")));
        assertFalse(Files.exists(bundle.root.resolve("META-INF")));
        assertFalse(Files.exists(bundle.root.resolve("data")));
        assertFalse(Files.exists(bundle.root.resolve("assets/minecraft")));
        assertFalse(Files.exists(bundle.root.resolve("assets/unrelated")));
    }

    @Test
    public void unchangedJarReusesCompleteCacheWithoutRewritingAssets() throws Exception {
        jar("original.jar", ASSETS + "sounds/a.ogg", "audio");
        ThirdPartyAssetImporter.Bundle first = scan().get(0);
        Path sound = first.root.resolve(ASSETS + "sounds/a.ogg");
        Files.setLastModifiedTime(sound, FileTime.fromMillis(123456000));
        ThirdPartyAssetImporter.Bundle second = scan().get(0);
        assertTrue(second.reused);
        assertEquals(first.root, second.root);
        assertEquals(
            123456000,
            Files.getLastModifiedTime(sound)
                .toMillis());
    }

    @Test
    public void truncatedOrEditedCacheIsPreservedAndRebuilt() throws Exception {
        jar("original.jar", ASSETS + "sounds/a.ogg", "audio");
        ThirdPartyAssetImporter.Bundle first = scan().get(0);
        Files.write(first.root.resolve(ASSETS + "sounds/a.ogg"), "wrong".getBytes(StandardCharsets.UTF_8));
        ThirdPartyAssetImporter.Bundle repaired = scan().get(0);
        assertFalse(repaired.reused);
        assertEquals("audio", read(repaired.root.resolve(ASSETS + "sounds/a.ogg")));
        assertTrue(
            logs.stream()
                .anyMatch(line -> line.contains("Preserved invalid asset cache")));
        try (java.util.stream.Stream<Path> children = Files.list(first.root.getParent())) {
            assertTrue(
                children.anyMatch(
                    path -> path.getFileName()
                        .toString()
                        .startsWith(".invalid-")));
        }
    }

    @Test
    public void missingReceiptAndUnexpectedCacheFilesCannotBeMounted() throws Exception {
        jar("original.jar", ASSETS + "sounds/a.ogg", "audio");
        Path cache = scan().get(0).root;
        Files.delete(cache.resolve(".mobrewind-assets.properties"));
        assertFalse(scan().get(0).reused);
        Files.write(cache.resolve("unexpected"), new byte[] { 1 });
        assertFalse(scan().get(0).reused);
        assertFalse(Files.exists(cache.resolve("unexpected")));
    }

    @Test
    public void changedOriginalUsesNewChecksumAndRemovedOriginalDoesNotMountOrphanCache() throws Exception {
        Path original = jar("original.jar", ASSETS + "sounds/a.ogg", "first");
        Path first = scan().get(0).root;
        jar("original.jar", ASSETS + "sounds/a.ogg", "second");
        Path second = scan().get(0).root;
        assertNotEquals(first, second);
        assertTrue(Files.exists(first));
        assertEquals("second", read(second.resolve(ASSETS + "sounds/a.ogg")));
        Files.delete(original);
        assertTrue(scan().isEmpty());
    }

    @Test
    public void originalsAddedAfterInitialScanWorkWithoutRestart() throws Exception {
        assertTrue(scan().isEmpty());
        jar("original.jar", ASSETS + "sounds/a.ogg", "audio");
        assertEquals(1, scan().size());
    }

    @Test
    public void identicalDuplicatesDeduplicateButConflictingVersionsAreRejected() throws Exception {
        Path original = jar("a.jar", ASSETS + "sounds/a.ogg", "audio");
        Files.copy(original, original.resolveSibling("b.jar"));
        assertEquals(1, scan().size());
        jar("c.jar", ASSETS + "sounds/a.ogg", "other version");
        assertTrue(scan().isEmpty());
        assertTrue(
            logs.stream()
                .anyMatch(line -> line.contains("Multiple different original jars")));
    }

    @Test
    public void corruptArchiveDoesNotPreventAnotherInputFromLoading() throws Exception {
        Path original = jar("valid.jar", ASSETS + "sounds/a.ogg", "audio");
        Files.write(original.resolveSibling("bad.jar"), new byte[] { 0, 1, 2 });
        assertEquals(1, scan().size());
        assertTrue(
            logs.stream()
                .anyMatch(line -> line.contains("Cannot import bad.jar")));
    }

    @Test
    public void traversalAndBackslashEntriesNeverEscapeStaging() throws Exception {
        jar("traversal.jar", ASSETS + "textures/../../../../../../escaped.png", "no");
        assertTrue(scan().isEmpty());
        jar("backslash.jar", ASSETS + "textures/..\\escaped.png", "no");
        assertTrue(scan().isEmpty());
        assertFalse(Files.exists(game().resolve("escaped.png")));
        assertTrue(
            logs.stream()
                .anyMatch(line -> line.contains("Unsafe asset path")));
    }

    @Test
    public void inputAndCacheSymlinksCannotEscapeOwnedFolders() throws Exception {
        Path outside = temporary.newFolder("outside")
            .toPath();
        Files.createSymbolicLink(game().resolve("third-party"), outside);
        try {
            scan();
            fail("Directory symlink accepted");
        } catch (java.io.IOException expected) {
            assertTrue(
                expected.getMessage()
                    .contains("symlink"));
        }
        Files.delete(game().resolve("third-party"));
        jar("original.jar", ASSETS + "sounds/a.ogg", "audio");
        Path cache = scan().get(0).root;
        Path sound = cache.resolve(ASSETS + "sounds/a.ogg");
        Files.delete(sound);
        Path outsideFile = outside.resolve("untouched");
        Files.write(outsideFile, "outside".getBytes(StandardCharsets.UTF_8));
        Files.createSymbolicLink(sound, outsideFile);
        assertFalse(scan().get(0).reused);
        assertEquals("outside", read(outsideFile));
    }

    @Test
    public void expansionAndEntryCountLimitsRejectBombsWithoutPublishingPartialCaches() throws Exception {
        jar("original.jar", ASSETS + "sounds/a.ogg", "a string longer than the tiny test limit");
        assertTrue(
            new ThirdPartyAssetImporter(Collections.singleton("thalassophobia"), 8, 100, 20).scan(game(), logs::add)
                .isEmpty());
        jar("original.jar", ASSETS + "sounds/a.ogg", "123456", ASSETS + "sounds/b.ogg", "123456");
        assertTrue(
            new ThirdPartyAssetImporter(Collections.singleton("thalassophobia"), 8, 10, 20).scan(game(), logs::add)
                .isEmpty());
        assertTrue(
            new ThirdPartyAssetImporter(Collections.singleton("thalassophobia"), 100, 100, 1).scan(game(), logs::add)
                .isEmpty());
        try (java.util.stream.Stream<Path> children = Files.list(game().resolve("third-party/assets/thalassophobia"))) {
            assertEquals(0, children.count());
        }
    }

    @Test
    public void modernLanguagesAreConvertedWithScopedAliasesAndOriginalJsonPreserved() throws Exception {
        String json = "{\"entity.thalassophobia.colossoteus\":\"Géant\",\"item.thalassophobia.colossoteus_spawn_egg\":\"Œuf\","
            + "\"entity.thalassophobia.orca\":\"Do not rename our orca\",\"multiline\":\"one\\ntwo\",\"bad\\nkey\":\"no\"}";
        jar("original.jar", ASSETS + "lang/fr_fr.json", json);
        Path pack = scan().get(0).root;
        assertEquals(json, read(pack.resolve(ASSETS + "lang/fr_fr.json")));
        String legacy = read(pack.resolve(ASSETS + "lang/fr_FR.lang"));
        assertTrue(legacy.contains("entity.mobrewind.colossoteus.name=Géant\n"));
        assertTrue(legacy.contains("item.spawn_egg_colossoteus.name=Œuf\n"));
        assertFalse(legacy.contains("entity.mobrewind.orca"));
        assertFalse(legacy.contains("bad\nkey"));
        assertTrue(legacy.contains("multiline=one two\n"));
    }

    @Test
    public void legacyItemAtlasAliasesPreserveOriginalAndExistingLegacyTextures() throws Exception {
        jar(
            "original.jar",
            ASSETS + "textures/item/sonar_organ.png",
            "original pixels",
            ASSETS + "textures/item/nested/a.png.mcmeta",
            "{}",
            ASSETS + "textures/item/existing.png",
            "modern",
            ASSETS + "textures/items/existing.png",
            "legacy");
        Path pack = scan().get(0).root;
        assertEquals("original pixels", read(pack.resolve(ASSETS + "textures/item/sonar_organ.png")));
        assertEquals("original pixels", read(pack.resolve(ASSETS + "textures/items/sonar_organ.png")));
        assertEquals("{}", read(pack.resolve(ASSETS + "textures/items/nested/a.png.mcmeta")));
        assertEquals("legacy", read(pack.resolve(ASSETS + "textures/items/existing.png")));
        assertTrue(scan().get(0).reused);
    }

    @Test
    public void lootAndFossilLanguageAliasesAreScopedToTheOptionalPort() throws Exception {
        jar(
            "original.jar",
            ASSETS + "lang/en_us.json",
            "{\"item.thalassophobia.sonar_organ\":\"Sonar Organ\",\"item.thalassophobia.colossoteus_fossil\":\"Colossoteus Fossil\","
                + "\"item.thalassophobia.raw_fish_meat\":\"Raw Fish Meat\"}");
        String legacy = read(scan().get(0).root.resolve(ASSETS + "lang/en_US.lang"));
        assertTrue(legacy.contains("item.thalassophobia_sonar_organ.name=Sonar Organ"));
        assertTrue(legacy.contains("item.thalassophobia_colossoteus_fossil.name=Colossoteus Fossil"));
        assertTrue(legacy.contains("item.thalassophobia_raw_fish_meat.name=Raw Fish Meat"));
    }

    @Test
    public void importedEnglishEggUsesLegacySpawnPrefixWithImportedEntityName() throws Exception {
        jar(
            "original.jar",
            ASSETS + "lang/en_us.json",
            "{\"entity.thalassophobia.colossoteus\":\"Adult Colossoteus\","
                + "\"item.thalassophobia.colossoteus_spawn_egg\":\"Adult Colossoteus Spawn Egg\"}");
        String legacy = read(scan().get(0).root.resolve(ASSETS + "lang/en_US.lang"));
        assertTrue(legacy.contains("item.spawn_egg_colossoteus.name=Spawn Adult Colossoteus\n"));
        assertTrue(legacy.contains("item.thalassophobia.colossoteus_spawn_egg=Adult Colossoteus Spawn Egg\n"));
    }

    @Test
    public void preexistingLegacyLanguageIsNotOverwritten() throws Exception {
        jar(
            "original.jar",
            ASSETS + "lang/en_us.json",
            "{\"key\":\"modern\"}",
            ASSETS + "lang/en_US.lang",
            "key=legacy\n");
        assertEquals("key=legacy\n", read(scan().get(0).root.resolve(ASSETS + "lang/en_US.lang")));
    }
}
