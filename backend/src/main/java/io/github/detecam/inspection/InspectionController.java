package io.github.detecam.inspection;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.github.detecam.SameRequestTwice;
import io.github.detecam.auth.AppUser;
import io.github.detecam.inspection.InspectionMessages.Estimates;
import io.github.detecam.inspection.InspectionMessages.Finish;
import io.github.detecam.inspection.InspectionMessages.InspectionDetail;
import io.github.detecam.inspection.InspectionMessages.InspectionId;
import io.github.detecam.inspection.InspectionMessages.InspectionSummary;
import io.github.detecam.inspection.InspectionMessages.NewInspection;
import io.github.detecam.inspection.InspectionMessages.Observations;
import io.github.detecam.inspection.InspectionMessages.Spots;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 앱이 올리는 차례: 방, 점검, 방 윤곽, 자리, 관측 기기, 추정, 마치기. 어느 요청이든 다시 보내도 된다. */
@Tag(name = "점검")
@RestController
@RequestMapping("/api/v1/inspections")
class InspectionController {
    private final InspectionService service;

    InspectionController(InspectionService service) {
        this.service = service;
    }

    @Operation(summary = "점검 만들기", description = "같은 번호로 다시 보내면 새로 만들지 않고, 처음 만든 점검을 그대로 둔다.")
    @PostMapping
    InspectionId createInspection(@Valid @RequestBody NewInspection request, @AuthenticationPrincipal AppUser user) {
        return SameRequestTwice.handle(() -> {
            service.create(request, user);
            return new InspectionId(request.inspectionId());
        });
    }

    @Operation(summary = "점검 목록", description = "점검자는 자기 점검만, 관리자는 모두 본다. 최근 점검이 먼저다.")
    @GetMapping
    List<InspectionSummary> listInspections(@RequestParam(name = "room_id", required = false) Long roomId,
            @AuthenticationPrincipal AppUser user) {
        return service.list(roomId, user);
    }

    @Operation(summary = "점검 조회", description = "올린 자리, 관측 기기, 추정을 함께 준다. 방 윤곽은 outline으로 따로 받는다.")
    @GetMapping("/{id}")
    InspectionDetail getInspection(@PathVariable UUID id, @AuthenticationPrincipal AppUser user) {
        return service.detail(id, user);
    }

    @Operation(summary = "점검 마치기")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void finishInspection(@PathVariable UUID id, @Valid @RequestBody Finish request, @AuthenticationPrincipal AppUser user) {
        service.finish(id, request, user);
    }

    @Operation(summary = "방 윤곽 올리기", description = "책상 후보 desks가 있으면 거절한다.")
    @PutMapping("/{id}/outline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void saveOutline(@PathVariable UUID id, @Valid @RequestBody Outline outline,
            @AuthenticationPrincipal AppUser user) {
        service.saveOutline(id, outline, user);
    }

    @Operation(summary = "방 윤곽 받기")
    @GetMapping("/{id}/outline")
    Outline getOutline(@PathVariable UUID id, @AuthenticationPrincipal AppUser user) {
        return service.outline(id, user);
    }

    @Operation(summary = "자리 올리기", description = "seq가 같은 자리는 새 값으로 바꾼다.")
    @PostMapping("/{id}/spots")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void saveSpots(@PathVariable UUID id, @Valid @RequestBody Spots request, @AuthenticationPrincipal AppUser user) {
        service.saveSpots(id, request.spots(), user);
    }

    @Operation(summary = "관측 기기 올리기",
            description = "device_id가 같은 기기는 새 값으로 바꾼다. measurements가 가리키는 자리를 먼저 올려야 한다.")
    @PostMapping("/{id}/observations")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void saveObservations(@PathVariable UUID id, @Valid @RequestBody Observations request,
            @AuthenticationPrincipal AppUser user) {
        service.saveObservations(id, request.observations(), user);
    }

    @Operation(summary = "추정 올리기", description = "device_id가 같은 추정은 새 값으로 바꾼다. 그 기기를 먼저 올려야 한다.")
    @PostMapping("/{id}/estimates")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void saveEstimates(@PathVariable UUID id, @Valid @RequestBody Estimates request,
            @AuthenticationPrincipal AppUser user) {
        service.saveEstimates(id, request.estimates(), user);
    }
}
