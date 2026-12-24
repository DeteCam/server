package io.github.detecam.receiver;

import jakarta.validation.constraints.NotNull;

/** firmware는 가장 나중에 올라온 점검 때의 버전이다. hwRev는 관리자가 적기 전까지 없다. */
public record Receiver(@NotNull String serial, String hwRev, @NotNull Firmware firmware) {
}
