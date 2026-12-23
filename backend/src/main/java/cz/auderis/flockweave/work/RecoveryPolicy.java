package cz.auderis.flockweave.work;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@EnableScheduling
record RecoveryPolicy(@Value("${flockweave.recovery.escalation:PT15M}") Duration escalation,
        @Value("${flockweave.recovery.grace:PT45M}") Duration grace) {
    RecoveryPolicy {
        if (escalation.isNegative() || grace.isNegative()) {
            throw new IllegalArgumentException("Negative recovery delay");
        }
    }
}
