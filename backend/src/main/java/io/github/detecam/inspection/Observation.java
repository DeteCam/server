package io.github.detecam.inspection;

import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import io.github.detecam.NoMacAddress;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * 관측한 기기. 수신기의 GET /devices의 devices 하나에 measurements를 더한 것으로, JSON과 device_obs 표의 열을 함께 정한다.
 * MAC 주소는 앞 3바이트(oui)와 해시(mac_hash)만 받는다.
 */
@Embeddable
public record Observation(@NotNull @Positive Integer deviceId,
                          @NotNull @Pattern(regexp = "2\\.4|5") String band,
                          @NotNull @Positive Integer channel,
                          @NotNull @Pattern(regexp = "[0-9a-f]{2}(:[0-9a-f]{2}){2}") String oui,
                          @NotNull @Pattern(regexp = "[0-9a-f]{16}") String macHash,
                          @NotNull @PositiveOrZero Double pps,
                          @NotNull @Size(min = 1, max = 25) @JdbcTypeCode(SqlTypes.JSON)
                          List<@NotNull Double> features,
                          @NotNull @Min(0) @Max(1) Double cameraProb,
                          @NotNull @Enumerated(EnumType.STRING) Judged judged,
                          @NotNull @Size(max = 20) @JdbcTypeCode(SqlTypes.JSON)
                          List<@NotNull @Size(max = 200) @NoMacAddress String> reasons,
                          @NotNull Boolean csiAvailable,
                          @NotNull @Size(max = 1000) @JdbcTypeCode(SqlTypes.JSON)
                          List<@NotNull @Valid Measurement> measurements) {
    /** 카메라 의심, 애매함, 카메라 아님. */
    public enum Judged {
        camera, unsure, other
    }
}
