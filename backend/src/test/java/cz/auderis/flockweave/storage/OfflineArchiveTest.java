package cz.auderis.flockweave.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OfflineArchiveTest {
    @Test
    void shouldRestoreTheDatabaseAndEvidence(@TempDir Path home) throws IOException {
        // Given
        final Path data = Files.createDirectory(home.resolve("data"));
        Files.writeString(data.resolve("flockweave.mv.db"), "example");
        final String digest = "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824";
        Files.writeString(Files.createDirectory(data.resolve("artifacts")).resolve(digest), "hello");
        final Path backup = home.resolve("copy.zip");
        final Path target = home.resolve("restored");

        // When
        OfflineArchive.backup(data, backup);
        OfflineArchive.restore(target, backup);

        // Then
        assertThat(target.resolve("flockweave.mv.db")).hasContent("example");
        assertThat(target.resolve("artifacts").resolve(digest)).hasContent("hello");
        assertThatThrownBy(() -> OfflineArchive.restore(target, backup)).isInstanceOf(IOException.class);
        assertThatThrownBy(() -> OfflineArchive.backup(data, backup)).isInstanceOf(IOException.class);
    }

    @Test
    void shouldRejectAnOpenDatabase(@TempDir Path home) throws IOException {
        // Given
        final Path data = Files.createDirectory(home.resolve("data"));
        final Path db = Files.writeString(data.resolve("flockweave.mv.db"), "busy");
        final Path backup = home.resolve("copy.zip");
        try (FileChannel channel = FileChannel.open(db, StandardOpenOption.WRITE);
                var lock = channel.lock()) {
            // When / Then
            assertThat(lock.isValid()).isTrue();
            assertThatThrownBy(() -> OfflineArchive.backup(data, backup)).isInstanceOf(IOException.class);
            assertThat(backup).doesNotExist();
        }
    }

    @Test
    void shouldLeaveEmptyDestinationUntouchedOnChecksumMismatch(@TempDir Path home) throws IOException {
        // Given
        final Path archive = home.resolve("bad.zip");
        final Path data = Files.createDirectory(home.resolve("data"));
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            zip.putNextEntry(new ZipEntry("flockweave.mv.db"));
            zip.write(1);
            zip.putNextEntry(new ZipEntry("SHA256SUMS"));
            zip.write(2);
        }

        // When / Then
        assertThatThrownBy(() -> OfflineArchive.restore(data, archive)).isInstanceOf(IOException.class);
        assertThat(data).isEmptyDirectory();
    }

    @Test
    void shouldRejectUnexpectedPathsBeforeInstallingData(@TempDir Path home) throws IOException {
        // Given
        final Path archive = home.resolve("bad.zip");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            zip.putNextEntry(new ZipEntry("../outside"));
            zip.write(1);
        }

        // When / Then
        assertThatThrownBy(() -> OfflineArchive.restore(home.resolve("data"), archive)).isInstanceOf(IOException.class);
        assertThat(home.resolve("outside")).doesNotExist();
        assertThat(home.resolve("data")).doesNotExist();
    }
}
