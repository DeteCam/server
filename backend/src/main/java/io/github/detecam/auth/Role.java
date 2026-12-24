package io.github.detecam.auth;

/** 이름이 곧 DB와 JSON의 값이다. */
public enum Role {
    /** 관리자: 모든 점검을 본다. */
    admin,
    /** 점검자: 자기가 한 점검만 본다. */
    inspector
}
