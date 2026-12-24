package io.github.detecam.inspection;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/** 수신기를 둔 자리. 수신기의 POST /spots와 이름이 같고, JSON과 spot 표의 열을 함께 정한다. */
@Embeddable
public record Spot(@NotNull @Positive Integer seq,
                   @NotNull @Min(-1000) @Max(1000) Double x,
                   @NotNull @Min(-1000) @Max(1000) Double y,
                   @NotNull @Min(-1000) @Max(1000) Double z,
                   @NotNull @Min(-360) @Max(360) Double yaw,
                   @NotNull @Min(-90) @Max(90) Double pitch,
                   @NotNull @Min(-90) @Max(90) Double roll,
                   @NotNull @Valid @JdbcTypeCode(SqlTypes.JSON) PoseError poseError,
                   @NotNull @Enumerated(EnumType.STRING) Kind kind,
                   @NotNull @Enumerated(EnumType.STRING) Surface surface) {
    /** 자세의 추정한 표준편차. xy와 z는 m, yaw와 tilt는 도다. */
    public record PoseError(@NotNull @PositiveOrZero Double xy, @NotNull @PositiveOrZero Double z,
                            @NotNull @PositiveOrZero Double yaw, @NotNull @PositiveOrZero Double tilt) {
    }

    /** 가구 위, 벽 거치대. */
    public enum Kind {
        furniture, wall_mount
    }

    /** 놓인 면: 유전체, 금속. */
    public enum Surface {
        dielectric, metal
    }
}
