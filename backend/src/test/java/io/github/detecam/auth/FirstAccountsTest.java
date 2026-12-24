package io.github.detecam.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import io.github.detecam.ServerTest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/** .env에 적은 계정과 비밀값. */
@ServerTest
@Transactional
class FirstAccountsTest {
    private static final String SECRET = "test-only-secret-test-only-secret";

    @Autowired
    private AppUserRepository users;
    @Autowired
    private PasswordEncoder passwords;
    @Autowired
    private Validator validator;

    @Test
    void aPasswordChangedInTheEnvironmentReplacesTheOldOne() {
        String admin = UUID.randomUUID() + "@example.com";
        start(admin, "first-password");
        UUID id = users.findByEmail(admin).orElseThrow().id();
        start(admin, "second-password");
        AppUser user = users.findByEmail(admin).orElseThrow();
        assertThat(user.id()).isEqualTo(id);
        assertThat(passwords.matches("second-password", user.passwordHash())).isTrue();
        assertThat(passwords.matches("first-password", user.passwordHash())).isFalse();
    }

    @Test
    void anExampleAccountIsLockedOnceItIsNoLongerUsed() {
        start("admin@example.com", "local-admin-password");
        start("real-admin@example.com", "a-new-password");
        AppUser forgotten = users.findByEmail("admin@example.com").orElseThrow();
        assertThat(passwords.matches("local-admin-password", forgotten.passwordHash())).isFalse();
    }

    @Test
    void theExampleSecretsWorkOnlyOnThisComputer() throws IOException {
        Properties example = new Properties();
        try (var file = Files.newBufferedReader(Path.of("../.env.example"))) {
            example.load(file);
        }
        String secret = example.getProperty("DETECAM_JWT_SECRET");
        var admin = account(example, "ADMIN");
        var inspector = account(example, "INSPECTOR");
        assertThat(example.getProperty("DETECAM_LISTEN")).isEqualTo("127.0.0.1");
        assertThat(AuthProperties.EXAMPLE_EMAILS).containsOnly(admin.email(), inspector.email());

        var newAdmin = new AuthProperties.Account(admin.email(), "a-new-password");
        var newInspector = new AuthProperties.Account(inspector.email(), "another-new-password");
        assertThat(problems(new AuthProperties(secret, 24, "127.0.0.1", admin, inspector))).isEmpty();
        assertThat(problems(new AuthProperties(SECRET, 24, "0.0.0.0", newAdmin, newInspector))).isEmpty();
        assertThat(problems(new AuthProperties(secret, 24, "0.0.0.0", newAdmin, newInspector))).hasSize(1);
        assertThat(problems(new AuthProperties(SECRET, 24, "0.0.0.0", admin, newInspector))).hasSize(1);
        assertThat(problems(new AuthProperties(SECRET, 24, "0.0.0.0", newAdmin, inspector))).hasSize(1);
    }

    @Test
    void accountsThatCannotWorkAreRefusedAtTheStart() {
        var one = new AuthProperties.Account("a@example.com", "a-new-password");
        var same = new AuthProperties.Account(" A@example.com".strip(), "another-new-password");
        assertThat(problems(new AuthProperties(SECRET, 24, "0.0.0.0", one, same)))
                .containsOnly("관리자와 점검자의 메일이 달라야 합니다");
        var korean = new AuthProperties.Account("b@example.com", "가".repeat(25));
        assertThat(problems(new AuthProperties(SECRET, 24, "0.0.0.0", one, korean)))
                .containsOnly("비밀번호가 너무 깁니다. 영문은 72자, 한글은 24자까지입니다");
    }

    private void start(String adminEmail, String adminPassword) {
        var admin = new AuthProperties.Account(adminEmail, adminPassword);
        var inspector = new AuthProperties.Account(ServerTest.INSPECTOR, ServerTest.PASSWORD);
        new FirstAccounts(new AuthProperties(SECRET, 24, "127.0.0.1", admin, inspector), users, passwords).run(null);
    }

    private static AuthProperties.Account account(Properties example, String who) {
        return new AuthProperties.Account(example.getProperty("DETECAM_" + who + "_EMAIL"),
                example.getProperty("DETECAM_" + who + "_PASSWORD"));
    }

    private Set<String> problems(AuthProperties properties) {
        return validator.validate(properties).stream().map(ConstraintViolation::getMessage).collect(Collectors.toSet());
    }
}
