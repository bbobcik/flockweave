package cz.auderis.flockweave;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

/** Starts the Flockweave service. */
@SpringBootApplication
public class FlockweaveApplication {
    /** Starts the application using the provided arguments. */
    public static void main(String[] args) {
        SpringApplication.run(FlockweaveApplication.class, args);
    }

    /** Supplies the service's UTC clock. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
