package io.github.detecam.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * 비밀번호를 끝없이 넣어 보는 것을 막는다. 계정과 접속한 주소가 같은 로그인을 5분에 10번까지 받고, 맞으면 처음부터 다시 센다.
 * 서버가 한 대라 메모리에 두고, 서버를 다시 켜면 지워진다.
 */
@Component
class LoginAttempts {
    static final int LIMIT = 10;
    static final Duration PERIOD = Duration.ofMinutes(5);
    private static final int REMEMBERED = 10_000;

    private record Count(int tries, Instant until) {
    }

    private final Clock clock;
    /** 아무 메일이나 계속 보내도 메모리가 늘지 않게, 넘치면 오래된 것부터 버린다. */
    private final Map<String, Count> counts = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Count> eldest) {
            return size() > REMEMBERED;
        }
    };

    LoginAttempts() {
        this(Clock.systemUTC());
    }

    LoginAttempts(Clock clock) {
        this.clock = clock;
    }

    /** 비밀번호를 견주기 전에 센다. 나중에 세면 한꺼번에 보낸 요청이 모두 빠져나간다. */
    synchronized boolean allow(String who) {
        Instant now = clock.instant();
        Count before = counts.get(who);
        if (before == null || !now.isBefore(before.until())) {
            counts.remove(who);
            counts.put(who, new Count(1, now.plus(PERIOD)));
            return true;
        }
        counts.put(who, new Count(Math.min(before.tries() + 1, LIMIT + 1), before.until()));
        return before.tries() < LIMIT;
    }

    synchronized void clear(String who) {
        counts.remove(who);
    }
}
