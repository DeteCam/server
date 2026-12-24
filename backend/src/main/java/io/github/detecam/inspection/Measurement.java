package io.github.detecam.inspection;

import com.fasterxml.jackson.annotation.JsonInclude;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * 한 자리에서 한 기기를 잰 결과. 수신기의 GET /measure/{id}의 답에서 eta_s만 뺀 것이다. 실패한 측정도 넣는다.
 * 퍼짐과 믿을 만한 정도는 done에만 있고, done이면 실패 이유가 null이다.
 */
public record Measurement(@NotNull @Positive Integer measureId, @NotNull @Positive Integer spot,
                          @NotNull @Positive Integer deviceId, @NotNull State state,
                          @JsonInclude(JsonInclude.Include.ALWAYS) FailReason failReason,
                          @PositiveOrZero Double mapSpreadDeg, Confidence confidence) {
    public enum State {
        done, failed
    }

    /** 신호 없음, 패킷 부족, 머리 걸림, 전압 부족, 계산 실패, 프로그램 문제. */
    public enum FailReason {
        no_signal, few_packets, head_stuck, undervoltage, compute, internal
    }
}
