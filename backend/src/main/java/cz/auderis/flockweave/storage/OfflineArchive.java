package cz.auderis.flockweave.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Enumeration;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Copies the stopped service's file database and content-addressed evidence together. */
final class OfflineArchive {
    private static final String DATABASE = "flockweave.mv.db";
    private static final String MANIFEST = "SHA256SUMS";
    private static final String ARTIFACTS = "artifacts";
    private static final Pattern EVIDENCE = Pattern.compile("artifacts/[0-9a-f]{64}");

    private OfflineArchive() {
    }

    static void backup(Path data, Path archive) throws IOException {
        final Path db = data.resolve(DATABASE);
        if (!Files.isRegularFile(db, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(data)) {
            throw new IOException("Missing database or unsafe data path. Check the working directory.");
        }
        try (FileChannel channel = FileChannel.open(db, StandardOpenOption.READ, StandardOpenOption.WRITE,
                LinkOption.NOFOLLOW_LINKS); FileLock lock = channel.tryLock()) {
            if (lock == null) {
                throw busy();
            }
            writeArchive(data, archive, Channels.newInputStream(channel));
        } catch (OverlappingFileLockException exception) {
            throw busy();
        }
    }

    private static IOException busy() {
        return new IOException("Database in use. Stop Flockweave before backup.");
    }

    private static void writeArchive(Path data, Path archive, InputStream db) throws IOException {
        final Path parent = archive.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        final Path pending = Files.createTempFile(parent, ".flockweave-", ".part");
        try {
            final Map<String, String> hashes = new TreeMap<>();
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(pending))) {
                zip.putNextEntry(new ZipEntry(DATABASE));
                hashes.put(DATABASE, copy(db, zip));
                writeEvidence(data.resolve(ARTIFACTS), zip, hashes);
                zip.putNextEntry(new ZipEntry(MANIFEST));
                zip.write(manifest(hashes));
            }
            Files.move(pending, archive);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    private static void writeEvidence(Path directory, ZipOutputStream zip, Map<String, String> hashes)
            throws IOException {
        if (Files.notExists(directory, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw invalid();
        }
        try (var files = Files.newDirectoryStream(directory)) {
            for (final Path file : files) {
                final String name = ARTIFACTS + "/" + file.getFileName();
                if (!EVIDENCE.matcher(name).matches() || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                    throw invalid();
                }
                zip.putNextEntry(new ZipEntry(name));
                try (InputStream input = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
                    final String digest = copy(input, zip);
                    if (!digest.equals(file.getFileName().toString())) {
                        throw invalid();
                    }
                    hashes.put(name, digest);
                }
            }
        }
    }

    static void restore(Path data, Path archive) throws IOException {
        if (!Files.isRegularFile(archive, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Select a regular ZIP file to restore.");
        }
        if (Files.exists(data, LinkOption.NOFOLLOW_LINKS)) {
            requireEmpty(data);
        }
        final Path staging = Files.createTempDirectory(data.toAbsolutePath().getParent(), ".restore-");
        try {
            Files.createDirectory(staging.resolve(ARTIFACTS));
            try (ZipFile zip = new ZipFile(archive.toFile(), StandardCharsets.UTF_8)) {
                extract(zip, staging);
            }
            if (Files.exists(data, LinkOption.NOFOLLOW_LINKS)) {
                requireEmpty(data);
                Files.delete(data);
            }
            Files.move(staging, data);
        } finally {
            if (Files.exists(staging)) {
                discard(staging);
            }
        }
    }

    private static void requireEmpty(Path directory) throws IOException {
        if (Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            try (var entries = Files.newDirectoryStream(directory)) {
                if (!entries.iterator().hasNext()) {
                    return;
                }
            }
        }
        throw new IOException("Restore requires an empty data directory. Select a fresh volume.");
    }

    private static void extract(ZipFile zip, Path staging) throws IOException {
        final Map<String, String> hashes = new TreeMap<>();
        boolean hasManifest = false;
        final Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            final ZipEntry entry = entries.nextElement();
            final String name = entry.getName();
            if (MANIFEST.equals(name) && !hasManifest) {
                hasManifest = true;
            } else if (DATABASE.equals(name) || EVIDENCE.matcher(name).matches()) {
                try (InputStream input = zip.getInputStream(entry);
                        OutputStream output = Files.newOutputStream(staging.resolve(name), StandardOpenOption.CREATE_NEW)) {
                    final String digest = copy(input, output);
                    if (DATABASE.equals(name) ? entry.getSize() <= 0 : !name.equals(ARTIFACTS + "/" + digest)) {
                        throw invalid();
                    }
                    hashes.put(name, digest);
                }
            } else {
                throw invalid();
            }
        }
        if (!hasManifest || !hashes.containsKey(DATABASE)) {
            throw invalid();
        }
        final byte[] expected = manifest(hashes);
        try (InputStream input = zip.getInputStream(zip.getEntry(MANIFEST))) {
            if (!MessageDigest.isEqual(expected, input.readNBytes(expected.length + 1))) {
                throw invalid();
            }
        }
    }

    private static void discard(Path staging) throws IOException {
        final Path evidence = staging.resolve(ARTIFACTS);
        if (Files.isDirectory(evidence, LinkOption.NOFOLLOW_LINKS)) {
            try (var files = Files.newDirectoryStream(evidence)) {
                for (final Path file : files) {
                    Files.delete(file);
                }
            }
            Files.delete(evidence);
        }
        Files.deleteIfExists(staging.resolve(DATABASE));
        Files.delete(staging);
    }

    private static byte[] manifest(Map<String, String> hashes) {
        final StringBuilder text = new StringBuilder();
        hashes.forEach((name, digest) -> text.append(digest).append("  ").append(name).append('\n'));
        return text.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String copy(InputStream input, OutputStream output) throws IOException {
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            new DigestInputStream(input, digest).transferTo(output);
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static IOException invalid() {
        return new IOException("Unexpected file or checksum mismatch. Check the source and use a trusted backup.");
    }
}
