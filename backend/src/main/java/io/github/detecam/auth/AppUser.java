package io.github.detecam.auth;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

/** 계정. 번호가 임의의 UUID라, DB를 비우고 다시 만들어도 전에 준 토큰이 다른 사람을 가리키지 않는다. */
@Entity
public class AppUser {
    @Id
    private UUID id;
    private String email;
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role;

    protected AppUser() {
    }

    AppUser(String email, String passwordHash, Role role) {
        this.id = UUID.randomUUID();
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public UUID id() {
        return id;
    }

    public String email() {
        return email;
    }

    void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    String passwordHash() {
        return passwordHash;
    }

    public Role role() {
        return role;
    }

    public boolean isAdmin() {
        return role == Role.admin;
    }
}
