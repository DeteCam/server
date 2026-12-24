package io.github.detecam.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** application.yml의 detecam 아래 값. 비밀번호와 비밀 키는 환경 변수로만 받는다. */
@Validated
@ConfigurationProperties("detecam")
record AuthProperties(@NotNull @Size(min = 32, message = "32자 이상이어야 합니다") String jwtSecret,
                      @Positive int tokenHours, @Valid @NotNull Account admin, @Valid @NotNull Account inspector) {
    record Account(@NotBlank @Email String email,
                   @NotNull @Size(min = 8, max = 72, message = "8자에서 72자 사이여야 합니다") String password) {
    }
}
