package io.github.detecam.inspection;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 방 윤곽. 수신기의 PUT /room에서 space, size, desks를 뺀 것이다. 책상 후보 desks는 좌석 정보라 받지 않는다(R10).
 * 보내지 않은 목록은 돌려줄 때도 없다.
 */
public record Outline(@NotEmpty @Size(max = 2000) List<@NotNull @Valid Plane> planes,
                      @Size(max = 2000) List<@NotNull @Valid Polygon> furnitureTops,
                      @Size(max = 2000) List<@NotNull @Valid WallSpot> wallSpots,
                      @Size(max = 2000) List<@NotNull @Valid Polygon> obstacles) {
    /** 면 위의 한 점과, 방 안쪽을 보는 길이 1의 방향. */
    public record Plane(@NotNull PlaneType type,
                        @NotNull @Size(min = 3, max = 3) List<@NotNull @Min(-1000) @Max(1000) Double> point,
                        @NotNull @Size(min = 3, max = 3) List<@NotNull @Min(-1) @Max(1) Double> normal) {
    }

    public enum PlaneType {
        wall, ceiling, floor
    }

    public record Polygon(@NotNull @Size(min = 3, max = 2000)
                          List<@NotNull @Size(min = 3, max = 3) List<@NotNull @Min(-1000) @Max(1000) Double>> points) {
    }

    public record WallSpot(@NotNull @Min(-1000) @Max(1000) Double x, @NotNull @Min(-1000) @Max(1000) Double y,
                           @NotNull @Min(-1000) @Max(1000) Double z, @NotNull @Min(-360) @Max(360) Double yaw) {
    }
}
