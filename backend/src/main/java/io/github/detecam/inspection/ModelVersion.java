package io.github.detecam.inspection;

import io.github.detecam.NoMacAddress;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 점검할 때 수신기에 있던 판별 모델. */
public record ModelVersion(@NotBlank @Size(max = 50) @NoMacAddress String version,
                           @NotBlank @Size(max = 64) @NoMacAddress String sha256) {
}
