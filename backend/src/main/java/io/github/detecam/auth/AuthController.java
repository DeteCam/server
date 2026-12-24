package io.github.detecam.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import io.github.detecam.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Tag(name = "로그인")
@RestController
class AuthController {
    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder tokens;
    private final Duration lifetime;
    /** 없는 계정일 때도 같은 시간이 걸리게 견주는 값. 걸린 시간으로 어떤 메일이 가입했는지 알 수 없다. */
    private final String nobodysHash;
    private final LoginAttempts attempts;

    AuthController(AppUserRepository users, PasswordEncoder passwords, JwtEncoder tokens, AuthProperties properties,
            LoginAttempts attempts) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.lifetime = Duration.ofHours(properties.tokenHours());
        this.nobodysHash = passwords.encode("nobody");
        this.attempts = attempts;
    }

    record LoginRequest(@NotNull @Size(max = 254) String email, @NotNull @Size(max = 200) String password) {
    }

    /** expiresIn은 토큰이 끝날 때까지 남은 초다. */
    record LoginResponse(@NotNull String accessToken, @NotNull Long expiresIn, @NotNull String email,
                         @NotNull Role role) {
    }

    @Operation(summary = "로그인", description = "받은 access_token을 다른 요청의 Authorization: Bearer 뒤에 붙인다. "
            + "같은 계정으로 10번 틀리면 5분 동안 429로 답한다.")
    @SecurityRequirements
    @PostMapping("/api/v1/auth/login")
    LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest from) {
        String email = normal(request.email());
        String who = email + " " + from.getRemoteAddr();
        if (!attempts.allow(who)) {
            throw ApiException.tooManyRequests("로그인을 너무 많이 틀렸습니다. 5분 뒤에 다시 하세요");
        }
        AppUser user = users.findByEmail(email).orElse(null);
        boolean matches = passwords.matches(request.password(), user == null ? nobodysHash : user.passwordHash());
        if (user == null || !matches) {
            throw ApiException.unauthorized("메일이나 비밀번호가 맞지 않습니다");
        }
        attempts.clear(who);
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().subject(user.id().toString())
                .issuedAt(now).expiresAt(now.plus(lifetime)).build();
        String token = tokens.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new LoginResponse(token, lifetime.toSeconds(), user.email(), user.role());
    }

    static String normal(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
