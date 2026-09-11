package org.fentanylsolutions.mobrewind.thirdparty;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Reads original jars strictly as data. No game classes, classloading, network access or mod discovery. */
public final class ThirdPartyAssetImporter {

    private static final String RECEIPT = ".mobrewind-assets.properties";
    private static final String SCHEMA = "3";
    private final Set<String> namespaces;
    private final long entryLimit, totalLimit;
    private final int countLimit;

    public ThirdPartyAssetImporter(Set<String> namespaces) {
        this(namespaces, 32L * 1024 * 1024, 256L * 1024 * 1024, 20000);
    }

    ThirdPartyAssetImporter(Set<String> namespaces, long entryLimit, long totalLimit, int countLimit) {
        this.namespaces = new HashSet<>(namespaces);
        for (String namespace : namespaces) {
            if (!namespace.matches("[a-z0-9_-]+") || namespace.equals("minecraft") || namespace.equals("mobrewind"))
                throw new IllegalArgumentException("Unsafe asset namespace");
        }
        this.entryLimit = entryLimit;
        this.totalLimit = totalLimit;
        this.countLimit = countLimit;
    }

    public List<Bundle> scan(Path gameDirectory, Consumer<String> log) throws IOException {
        Path game = gameDirectory.toRealPath();
        Path root = directory(game.resolve("third-party"));
        Path inputs = directory(root.resolve("mods")), outputs = directory(root.resolve("assets"));
        List<Path> jars = new ArrayList<>();
        try (java.util.stream.Stream<Path> paths = Files.list(inputs)) {
            paths.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                .filter(
                    p -> p.getFileName()
                        .toString()
                        .toLowerCase(Locale.ROOT)
                        .endsWith(".jar"))
                .forEach(jars::add);
        }
        jars.sort(
            Comparator.comparing(
                p -> p.getFileName()
                    .toString()));
        Map<String, Bundle> selected = new LinkedHashMap<>();
        Set<String> ambiguous = new HashSet<>();
        for (Path jar : jars) {
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                if (zip.size() > countLimit) throw new IOException("Too many archive entries");
                String checksum = sha256(jar);
                for (String namespace : namespaces) {
                    if (!hasAssets(zip, namespace)) continue;
                    Bundle previous = selected.get(namespace);
                    if (previous != null && !previous.checksum.equals(checksum)) {
                        ambiguous.add(namespace);
                        log.accept(
                            "Multiple different original jars for " + namespace
                                + "; keep only one version in "
                                + inputs);
                        continue;
                    }
                    if (previous != null) continue; // Identical duplicate input, not a second resource pack.
                    selected.put(
                        namespace,
                        extract(zip, jar, directory(outputs.resolve(namespace)), namespace, checksum, log));
                }
            } catch (IOException | RuntimeException failure) {
                log.accept("Cannot import " + jar.getFileName() + ": " + failure.getMessage());
            }
        }
        for (String namespace : ambiguous) selected.remove(namespace);
        return Collections.unmodifiableList(new ArrayList<>(selected.values()));
    }

    private boolean hasAssets(ZipFile zip, String namespace) {
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            if (!entry.isDirectory() && allowed(entry.getName(), namespace)) return true;
        }
        return false;
    }

    private Bundle extract(ZipFile zip, Path jar, Path output, String namespace, String checksum, Consumer<String> log)
        throws IOException {
        Path cache = output.resolve(checksum);
        if (validCache(cache, namespace, checksum)) return new Bundle(namespace, checksum, cache, true);
        if (Files.exists(cache, LinkOption.NOFOLLOW_LINKS)) {
            // Preserve damaged/edited derived data, but never mount an incomplete cache.
            Path quarantine = output.resolve(".invalid-" + checksum + "-" + UUID.randomUUID());
            Files.move(cache, quarantine);
            log.accept("Preserved invalid asset cache at " + quarantine);
        }
        Path staging = Files.createTempDirectory(output, ".extract-");
        try {
            Properties receipt = new Properties();
            receipt.setProperty("schema", SCHEMA);
            receipt.setProperty("namespace", namespace);
            receipt.setProperty("sha256", checksum);
            Set<String> seen = new HashSet<>();
            long total = 0;
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory() || !allowed(name, namespace)) continue;
                if (!seen.add(name)) throw new IOException("Duplicate asset path: " + name);
                Path target = safeChild(staging, name);
                Files.createDirectories(target.getParent());
                long count = 0;
                try (InputStream input = zip.getInputStream(entry); OutputStream out = Files.newOutputStream(target)) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        count += read;
                        total += read;
                        if (count > entryLimit || total > totalLimit)
                            throw new IOException("Asset size limit exceeded");
                        out.write(buffer, 0, read);
                    }
                }
                receipt.setProperty("file:" + name, sha256(target));
            }
            LegacyAssetLanguages.convert(staging, namespace);
            legacyItemTextures(staging, namespace);
            Files.write(
                staging.resolve("pack.mcmeta"),
                "{\"pack\":{\"pack_format\":1,\"description\":\"Locally imported Mob Rewind assets\"}}"
                    .getBytes(StandardCharsets.UTF_8));
            // Include generated legacy language files and metadata in the cache integrity receipt.
            long generatedTotal = 0;
            int generatedCount = 0;
            try (java.util.stream.Stream<Path> paths = Files.walk(staging)) {
                for (Path file : (Iterable<Path>) paths.filter(Files::isRegularFile)::iterator) {
                    long size = Files.size(file);
                    generatedTotal += size;
                    if (size > entryLimit || generatedTotal > totalLimit || ++generatedCount > countLimit * 2)
                        throw new IOException("Generated asset size/count limit exceeded");
                    String relative = staging.relativize(file)
                        .toString()
                        .replace('\\', '/');
                    receipt.setProperty("file:" + relative, sha256(file));
                }
            }
            if (!checksum.equals(sha256(jar))) throw new IOException("Original jar changed during extraction");
            try (OutputStream out = Files.newOutputStream(staging.resolve(RECEIPT))) {
                receipt.store(out, "Derived local asset cache; original jar is never executed or redistributed");
            }
            if (Files.size(staging.resolve(RECEIPT)) > 4 * 1024 * 1024)
                throw new IOException("Asset receipt size limit exceeded");
            try {
                Files.move(staging, cache, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(staging, cache);
            }
            log.accept("Imported " + namespace + " assets from " + jar.getFileName() + " into " + cache);
            return new Bundle(namespace, checksum, cache, false);
        } finally {
            deleteStaging(staging);
        }
    }

    private boolean validCache(Path cache, String namespace, String checksum) {
        try {
            if (Files.isSymbolicLink(cache) || !Files.isDirectory(cache)) return false;
            Path manifest = safeChild(cache, RECEIPT);
            if (!Files.isRegularFile(manifest) || Files.size(manifest) > 4L * 1024 * 1024) return false;
            Properties receipt = new Properties();
            try (InputStream input = Files.newInputStream(manifest)) {
                receipt.load(input);
            }
            if (!SCHEMA.equals(receipt.getProperty("schema")) || !namespace.equals(receipt.getProperty("namespace"))
                || !checksum.equals(receipt.getProperty("sha256"))) return false;
            Set<Path> files = new HashSet<>();
            for (String key : receipt.stringPropertyNames()) {
                if (!key.startsWith("file:")) continue;
                String name = key.substring(5);
                if (!name.equals("pack.mcmeta") && !allowed(name, namespace)) return false;
                Path file = safeChild(cache, name);
                if (!Files.isRegularFile(file) || Files.size(file) > entryLimit
                    || !sha256(file).equals(receipt.getProperty(key))) return false;
                files.add(file);
            }
            if (files.isEmpty() || files.size() > countLimit * 2 || !files.contains(cache.resolve("pack.mcmeta")))
                return false;
            files.add(manifest);
            try (java.util.stream.Stream<Path> paths = Files.walk(cache)) {
                for (Path path : (Iterable<Path>) paths::iterator) {
                    if (Files.isSymbolicLink(path)) return false;
                    if (!Files.isDirectory(path) && !files.remove(path)) return false;
                }
            }
            return files.isEmpty();
        } catch (IOException | RuntimeException invalid) {
            return false;
        }
    }

    private static void legacyItemTextures(Path pack, String namespace) throws IOException {
        Path modern = pack.resolve("assets")
            .resolve(namespace)
            .resolve("textures/item");
        Path legacy = modern.resolveSibling("items");
        if (!Files.isDirectory(modern)) return;
        try (java.util.stream.Stream<Path> files = Files.walk(modern)) {
            for (Path source : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                Path destination = legacy.resolve(modern.relativize(source));
                if (Files.exists(destination)) continue;
                Files.createDirectories(destination.getParent());
                Files.copy(source, destination);
            }
        }
    }

    private static boolean allowed(String name, String namespace) {
        String prefix = "assets/" + namespace + "/";
        if (!name.startsWith(prefix)) return false;
        String path = name.substring(prefix.length());
        return path.equals("sounds.json")
            || ((path.startsWith("geo/") || path.startsWith("animations/")
                || path.startsWith("models/")
                || path.startsWith("geckolib/")) && path.endsWith(".json"))
            || (path.startsWith("textures/") && (path.endsWith(".png") || path.endsWith(".mcmeta")))
            || (path.startsWith("sounds/") && path.endsWith(".ogg"))
            || (path.startsWith("lang/") && (path.endsWith(".json") || path.endsWith(".lang")));
    }

    private static Path directory(Path path) throws IOException {
        if (Files.isSymbolicLink(path)) throw new IOException("Refusing symlink directory: " + path);
        Files.createDirectories(path);
        if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Not a directory: " + path);
        return path;
    }

    private static Path safeChild(Path root, String name) throws IOException {
        if (name.isEmpty() || name.startsWith("/") || name.indexOf('\\') >= 0 || name.indexOf(':') >= 0)
            throw new IOException("Unsafe asset path: " + name);
        Path path = root;
        for (String part : name.split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals(".."))
                throw new IOException("Unsafe asset path: " + name);
            path = path.resolve(part);
            if (Files.isSymbolicLink(path)) throw new IOException("Refusing symlink asset: " + name);
        }
        return path;
    }

    public static String sha256(Path path) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
        try (InputStream input = Files.newInputStream(path)) {
            byte[] bytes = new byte[8192];
            int count;
            while ((count = input.read(bytes)) != -1) digest.update(bytes, 0, count);
        }
        StringBuilder result = new StringBuilder(64);
        for (byte value : digest.digest()) result.append(String.format(Locale.ROOT, "%02x", value & 255));
        return result.toString();
    }

    private static void deleteStaging(Path staging) throws IOException {
        if (!Files.exists(staging, LinkOption.NOFOLLOW_LINKS)) return;
        Files.walkFileTree(staging, new SimpleFileVisitor<Path>() {

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path directory, IOException failure) throws IOException {
                if (failure != null) throw failure;
                Files.delete(directory);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    public static final class Bundle {

        public final String namespace, checksum;
        public final Path root;
        public final boolean reused;

        private Bundle(String namespace, String checksum, Path root, boolean reused) {
            this.namespace = namespace;
            this.checksum = checksum;
            this.root = root;
            this.reused = reused;
        }
    }
}
