package io.github.detecam.inspection;

import java.util.List;

import io.github.detecam.NoMacAddress;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 점검할 때 수신기에 있던 보정표 하나. */
public record Calibration(@NotNull @Pattern(regexp = "2\\.4|5") String band,
                          @NotNull @Size(max = 100) List<@NotNull @Positive Integer> channels,
                          @NotNull Spot.Surface surface,
                          @NotBlank @Size(max = 50) @NoMacAddress String version,
                          @NotBlank @Size(max = 64) @NoMacAddress String sha256) {
}
