package cz.auderis.flockweave;

import cz.auderis.flockweave.storage.Maintenance;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.time.Clock;

/** Starts the Flockweave service. */
@SpringBootApplication
public class FlockweaveApplication {
    /** Starts the application using the provided arguments. */
    public static void main(String[] args) {
        if (args.length > 0 && !args[0].startsWith("--")) {
            try {
                Maintenance.run(args);
            } catch (AccessDeniedException exception) {
                System.err.println("Offline operation denied. Check data and backup directory permissions.");
                System.exit(1);
            } catch (IOException exception) {
                System.err.println("Offline operation failed: " + exception.getMessage());
                System.exit(1);
            }
            return;
        }
        SpringApplication.run(FlockweaveApplication.class, args);
    }

    /** Supplies the service's UTC clock. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
