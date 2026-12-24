package io.github.detecam.receiver;

import io.github.detecam.NoMacAddress;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 수신기 데몬과 Pico의 버전. */
public record Firmware(@NotBlank @Size(max = 50) @NoMacAddress String daemon,
                       @Size(max = 50) @NoMacAddress String pico) {
}
