package io.github.detecam.inspection;

import java.util.List;

import io.github.detecam.NoMacAddress;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * 한 기기의 추정 위치. 수신기의 GET /result의 답에서 advice만 뺀 것이다. 서버는 이 값을 계산하거나 고치지 않는다.
 * confirmed, foundXyz, note는 사용자가 확인한 결과다. 없으면 보내지 않는다.
 */
public record Estimate(@NotNull @Positive Integer deviceId,
                       @NotNull @Min(-1000) @Max(1000) Double x,
                       @NotNull @Min(-1000) @Max(1000) Double y,
                       @NotNull @Min(-1000) @Max(1000) Double z,
                       @NotNull @Min(-360) @Max(360) Double azimuth,
                       @NotNull @Min(-90) @Max(90) Double elevation,
                       @NotNull @Positive Integer fromSpot,
                       @NotNull @Valid Zone zone,
                       @NotNull @PositiveOrZero Double mapSpreadM,
                       @NotNull Confidence confidence,
                       @NotNull @Size(max = 8) List<@NotNull @Valid Point> suspectDesks,
                       @NotBlank @Size(max = 50) @NoMacAddress String methodVer,
                       Confirmed confirmed,
                       @Size(min = 3, max = 3) List<@NotNull @Min(-1000) @Max(1000) Double> foundXyz,
                       @Size(max = 1000) @NoMacAddress String note) {
    /** 의심 구역: AR 좌표축과 나란한 상자의 두 모서리. */
    public record Zone(@NotNull @Size(min = 3, max = 3) List<@NotNull @Min(-1000) @Max(1000) Double> min,
                       @NotNull @Size(min = 3, max = 3) List<@NotNull @Min(-1000) @Max(1000) Double> max) {
    }

    /** 찾음, 아님, 모름. */
    public enum Confirmed {
        found, not_found, unknown
    }
}
