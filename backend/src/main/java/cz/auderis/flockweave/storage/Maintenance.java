package cz.auderis.flockweave.storage;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

/** Offline commands operate only on the documented default data layout. */
public final class Maintenance {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter
            .ofPattern("uuuuMMdd-HHmmss'Z'", Locale.ROOT).withZone(ZoneOffset.UTC);
    private static final Pattern NAME = Pattern.compile("[a-zA-Z0-9][a-zA-Z0-9._-]*\\.zip");

    private Maintenance() {
    }

    /** Dispatches before Spring can open the database or create an operator. */
    public static void run(String[] args) throws IOException {
        final Path data = Path.of("data");
        final Path directory = Path.of(System.getProperty("flockweave.backups", "backups"));
        if (System.getenv("FLOCKWEAVE_ARTIFACTS_ROOT") != null || System.getenv("SPRING_DATASOURCE_URL") != null
                || System.getProperty("flockweave.artifacts.root") != null || System.getProperty("spring.datasource.url") != null) {
            throw new IOException("Custom storage detected. Copy the database and evidence together while offline.");
        }
        if ("backup".equals(args[0]) && args.length == 1) {
            final Path archive = directory.resolve("flockweave-" + TIMESTAMP.format(Instant.now()) + ".zip");
            OfflineArchive.backup(data, archive);
            System.out.println("Backup complete: " + archive);
        } else if ("restore".equals(args[0]) && args.length == 2 && NAME.matcher(args[1]).matches()) {
            OfflineArchive.restore(data, directory.resolve(args[1]));
            System.out.println("Restore verified. Check the restored access grants before reconnecting clients.");
        } else {
            throw new IOException("Use backup or restore <filename.zip>.");
        }
    }
}
