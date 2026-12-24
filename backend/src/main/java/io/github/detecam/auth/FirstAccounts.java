package io.github.detecam.auth;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** 1차에는 가입 화면이 없다. 서버를 켤 때 환경 변수에 적은 관리자와 점검자 계정이 없으면 만든다. */
@Component
class FirstAccounts implements ApplicationRunner {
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
        create(properties.admin(), Role.admin);
        create(properties.inspector(), Role.inspector);
    }

    private void create(AuthProperties.Account account, Role role) {
        String email = AuthController.normal(account.email());
        if (users.findByEmail(email).isEmpty()) {
            users.save(new AppUser(email, passwords.encode(account.password()), role));
        }
    }
}
