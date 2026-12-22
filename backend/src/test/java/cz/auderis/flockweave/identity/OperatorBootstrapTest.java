package cz.auderis.flockweave.identity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class OperatorBootstrapTest {
    @Autowired
    private OperatorBootstrap bootstrap;
    @Autowired
    private OperatorRepository operators;
    @Autowired
    private PasswordEncoder encoder;

    @Test
    void shouldKeepOneAccountWhenFirstRunsCompete(@TempDir Path directory) throws Exception {
        operators.deleteAll();
        final String first = UUID.randomUUID().toString();
        final String second = UUID.randomUUID().toString();
        final Path firstFile = Files.writeString(directory.resolve("first"), first);
        final Path secondFile = Files.writeString(directory.resolve("second"), second);
        try (final var executor = Executors.newFixedThreadPool(2)) {
            final java.util.concurrent.Future<Void> one = executor.submit(() -> { bootstrap.initialize(firstFile); return null; });
            final java.util.concurrent.Future<Void> two = executor.submit(() -> { bootstrap.initialize(secondFile); return null; });
            one.get();
            two.get();
        }
        final String stored = operators.findById(1).orElseThrow().passwordHash();
        assertThat(operators.count()).isEqualTo(1);
        assertThat(encoder.matches(first, stored) ^ encoder.matches(second, stored)).isTrue();
        bootstrap.initialize(firstFile);
        assertThat(operators.findById(1).orElseThrow().passwordHash()).isEqualTo(stored);
    }
}
