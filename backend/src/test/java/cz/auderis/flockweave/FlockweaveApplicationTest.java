package cz.auderis.flockweave;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlockweaveApplicationTest {
    @Autowired
    private Clock clock;

    @Test
    void shouldStartWithAClock() {
        assertThat(clock).isNotNull();
    }
}
