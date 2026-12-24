package io.github.detecam.auth;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** application.yml의 detecam 아래 값. 비밀번호와 비밀 키는 환경 변수로만 받는다. */
@Validated
@ConfigurationProperties("detecam")
record AuthProperties(@NotNull @Size(min = 32, message = "32자 이상이어야 합니다") String jwtSecret,
                      @Positive int tokenHours, @NotBlank String listen, @Valid @NotNull Account admin,
                      @Valid @NotNull Account inspector) {
    /** .env.example에 적혀 누구나 아는 값. */
    static final String EXAMPLE_JWT_SECRET = "local-only-secret-change-before-deploying";
    static final Set<String> EXAMPLE_EMAILS = Set.of("admin@example.com", "inspector@example.com");
    static final Set<String> EXAMPLE_PASSWORDS = Set.of("local-admin-password", "local-inspector-password");

    record Account(@NotBlank @Email String email,
                   @NotNull @Size(min = 8, max = 72, message = "8자에서 72자 사이여야 합니다") String password) {
        /** 비밀번호를 섞는 bcrypt가 72바이트까지만 받는다. 한글은 한 글자가 3바이트다. */
        @AssertTrue(message = "비밀번호가 너무 깁니다. 영문은 72자, 한글은 24자까지입니다")
        boolean isPasswordShortEnough() {
            return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
        }
    }

    @AssertTrue(message = "관리자와 점검자의 메일이 달라야 합니다")
    boolean isTwoAccounts() {
        return admin == null || inspector == null
                || !AuthController.normal(admin.email()).equals(AuthController.normal(inspector.email()));
    }

    @AssertTrue(message = "다른 기기에서 접속하게 열려면 .env의 DETECAM_JWT_SECRET, DETECAM_ADMIN_PASSWORD, "
            + "DETECAM_INSPECTOR_PASSWORD를 예시와 다른 값으로 바꿔야 합니다")
    boolean isSecretWhenOpen() {
        return "127.0.0.1".equals(listen) || admin == null || inspector == null
                || !(EXAMPLE_JWT_SECRET.equals(jwtSecret) || EXAMPLE_PASSWORDS.contains(admin.password())
                        || EXAMPLE_PASSWORDS.contains(inspector.password()));
    }
}
