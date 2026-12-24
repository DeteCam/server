package io.github.detecam.inspection;

import java.util.List;
import java.util.UUID;

import io.github.detecam.NoMacAddress;
import io.github.detecam.receiver.Firmware;
import io.github.detecam.receiver.Receiver;
import io.github.detecam.room.Room;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** /inspections에서 주고받는 요청과 답. 시각은 모두 phone_time_ms와 같은 1970년부터의 밀리초다. 답에서 빈 값은 필드째 빠진다. */
final class InspectionMessages {
    private InspectionMessages() {
    }

    /** serial, firmware, model, calibration은 수신기의 GET /status에서 받은 그대로다. model은 없을 수 있다. */
    record NewInspection(@NotNull UUID inspectionId, @NotNull @Positive Long phoneTimeMs, @NotNull Long roomId,
                         @NotBlank @Size(max = 50) @NoMacAddress String serial, @NotNull @Valid Firmware firmware,
                         @Valid ModelVersion model,
                         @NotNull @Size(max = 100) List<@NotNull @Valid Calibration> calibration) {
    }

    record InspectionId(@NotNull UUID inspectionId) {
    }

    /** status는 done(마침)이나 aborted(그만둠)다. */
    record Finish(@NotNull InspectionEntity.Status status, @NotNull @Positive Long endedAt) {
    }

    record Spots(@NotNull @Size(max = 1000) List<@NotNull @Valid Spot> spots) {
    }

    record Observations(@NotNull @Size(max = 1000) List<@NotNull @Valid Observation> observations) {
    }

    record Estimates(@NotNull @Size(max = 1000) List<@NotNull @Valid Estimate> estimates) {
    }

    /** 점검한 사람. */
    record Inspector(@NotNull UUID id, @NotNull String email) {
    }

    /** cameraCount는 카메라로 의심한(judged가 camera인) 기기의 수다. */
    record InspectionSummary(@NotNull UUID inspectionId, @NotNull Long phoneTimeMs, Long endedAt,
                             @NotNull InspectionEntity.Status status, @NotNull List<String> bands, @NotNull Room room,
                             @NotNull Inspector user, @NotNull String serial, @NotNull Long cameraCount) {
    }

    record InspectionDetail(@NotNull UUID inspectionId, @NotNull Long phoneTimeMs, Long endedAt,
                            @NotNull InspectionEntity.Status status, @NotNull List<String> bands, @NotNull Room room,
                            @NotNull Inspector user, @NotNull Receiver receiver, ModelVersion model,
                            @NotNull List<Calibration> calibration, @NotNull Boolean hasOutline,
                            @NotNull List<Spot> spots, @NotNull List<Observation> observations,
                            @NotNull List<Estimate> estimates) {
    }
}
