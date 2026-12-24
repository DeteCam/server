package io.github.detecam.auth;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 1차에는 가입 화면도 비밀번호를 바꾸는 화면도 없다. 서버를 켤 때마다 관리자와 점검자 계정을 환경 변수에 적은 대로 맞춘다:
 * 없으면 만들고, 비밀번호가 다르면 바꾼다. 비밀번호를 바꾸는 화면을 만들면 그때는 없는 계정만 만들게 고친다.
 */
@Component
class FirstAccounts implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(FirstAccounts.class);

    private final AuthProperties properties;
    private final AppUserRepository users;
    private final PasswordEncoder passwords;

    FirstAccounts(AuthProperties properties, AppUserRepository users, PasswordEncoder passwords) {
        this.properties = properties;
        this.users = users;
        this.passwords = passwords;
    }

    @Override
    public void run(ApplicationArguments args) {
        AuthProperties.Account admin = properties.admin();
        AuthProperties.Account inspector = properties.inspector();
        lockForgottenExamples(admin, inspector);
        match(admin, Role.admin);
        match(inspector, Role.inspector);
    }

    private void match(AuthProperties.Account account, Role role) {
        String email = AuthController.normal(account.email());
        AppUser user = users.findByEmail(email).orElse(null);
        if (user == null) {
            users.save(new AppUser(email, passwords.encode(account.password()), role));
        } else if (!passwords.matches(account.password(), user.passwordHash())) {
            user.setPasswordHash(passwords.encode(account.password()));
            users.save(user);
            log.info("{} 계정의 비밀번호를 환경 변수의 값으로 바꿨다", role);
        }
    }

    /** 메일을 바꾸면 예시 메일의 계정이 공개된 비밀번호로 남는다. 점검이 딸려 있을 수 있어 지우지 않고 로그인만 막는다. */
    private void lockForgottenExamples(AuthProperties.Account admin, AuthProperties.Account inspector) {
        for (String email : AuthProperties.EXAMPLE_EMAILS) {
            if (email.equals(AuthController.normal(admin.email())) || email.equals(AuthController.normal(inspector.email()))) {
                continue;
            }
            users.findByEmail(email).ifPresent(user -> {
                if (AuthProperties.EXAMPLE_PASSWORDS.stream().anyMatch(p -> passwords.matches(p, user.passwordHash()))) {
                    user.setPasswordHash(passwords.encode(UUID.randomUUID().toString()));
                    users.save(user);
                    log.info("쓰지 않는 예시 계정 {}의 로그인을 막았다", email);
                }
            });
        }
    }
}
