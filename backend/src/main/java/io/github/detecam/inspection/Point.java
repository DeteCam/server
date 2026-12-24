package io.github.detecam.inspection;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** 그 점검의 AR 좌표(m). 원점은 폰이 AR을 켠 곳이라 점검마다 다르다. */
public record Point(@NotNull @Min(-1000) @Max(1000) Double x, @NotNull @Min(-1000) @Max(1000) Double y,
                    @NotNull @Min(-1000) @Max(1000) Double z) {
}
