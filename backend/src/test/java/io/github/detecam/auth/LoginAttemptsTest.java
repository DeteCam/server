package io.github.detecam.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LoginAttemptsTest {
    private Instant now = Instant.parse("2027-01-12T00:00:00Z");
    private final LoginAttempts attempts = new LoginAttempts(new Clock() {
        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    });

    /** 막힌 동안 계속 해 봐도 기다리는 시간이 늘지 않는다. 늘면 남이 관리자를 계속 막아 둘 수 있다. */
    @Test
    void theWaitEndsFiveMinutesAfterTheFirstTry() {
        for (int i = 0; i < LoginAttempts.LIMIT; i++) {
            assertThat(attempts.allow("a")).isTrue();
        }
        now = now.plus(LoginAttempts.PERIOD).minus(Duration.ofSeconds(1));
        assertThat(attempts.allow("a")).isFalse();
        assertThat(attempts.allow("b")).isTrue();
        now = now.plusSeconds(1);
        assertThat(attempts.allow("a")).isTrue();
    }
}
