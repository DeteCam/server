package io.github.detecam.inspection;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.detecam.ApiException;
import io.github.detecam.auth.AppUser;
import io.github.detecam.inspection.InspectionMessages.Finish;
import io.github.detecam.inspection.InspectionMessages.InspectionDetail;
import io.github.detecam.inspection.InspectionMessages.InspectionSummary;
import io.github.detecam.inspection.InspectionMessages.Inspector;
import io.github.detecam.inspection.InspectionMessages.NewInspection;
import io.github.detecam.receiver.ReceiverRepository;
import io.github.detecam.room.RoomEntity;
import io.github.detecam.room.RoomRepository;
import io.github.detecam.storage.FileStorage;
import tools.jackson.databind.json.JsonMapper;

/**
 * 점검을 받고 돌려준다. 받은 값은 계산하지 않고 그대로 저장한다. 폰이 같은 요청을 다시 보내도 결과가 같다: 점검은
 * inspection_id, 자리는 seq, 기기와 추정은 device_id가 같으면 새로 만들지 않고 바꾼다.
 */
@Service
class InspectionService {
    private final InspectionRepository inspections;
    private final SpotRepository spots;
    private final DeviceObsRepository devices;
    private final EstimateRepository estimates;
    private final RoomRepository rooms;
    private final ReceiverRepository receivers;
    private final FileStorage files;
    private final JsonMapper json;

    InspectionService(InspectionRepository inspections, SpotRepository spots, DeviceObsRepository devices,
            EstimateRepository estimates, RoomRepository rooms, ReceiverRepository receivers, FileStorage files,
            JsonMapper json) {
        this.inspections = inspections;
        this.spots = spots;
        this.devices = devices;
        this.estimates = estimates;
        this.rooms = rooms;
        this.receivers = receivers;
        this.files = files;
        this.json = json;
    }

    // ---------------------------------------------------------------- 올리기: 점검한 사람만

    @Transactional
    public void create(NewInspection request, AppUser user) {
        InspectionEntity existing = inspections.findById(request.inspectionId()).orElse(null);
        if (existing != null) {
            requireOwner(existing, user);
            return;
        }
        RoomEntity room = rooms.findById(request.roomId())
                .orElseThrow(() -> ApiException.badRequest("room_id: " + request.roomId() + "번 방이 없습니다"));
        inspections.save(new InspectionEntity(request.inspectionId(), room, user,
                receivers.register(request.serial(), request.firmware()), request.model(), request.calibration(),
                Instant.ofEpochMilli(request.phoneTimeMs())));
    }

    @Transactional
    public void finish(UUID id, Finish request, AppUser user) {
        if (request.status() == InspectionEntity.Status.open) {
            throw ApiException.badRequest("status: done이나 aborted여야 합니다");
        }
        writable(id, user).finish(request.status(), Instant.ofEpochMilli(request.endedAt()));
    }

    @Transactional
    public void saveOutline(UUID id, Outline outline, AppUser user) {
        InspectionEntity inspection = writable(id, user);
        String key = "outlines/" + inspection.id() + ".json";
        files.put(key, json.writeValueAsBytes(outline));
        inspection.setOutlineS3Key(key);
    }

    @Transactional
    public void saveSpots(UUID id, List<Spot> request, AppUser user) {
        InspectionEntity inspection = writable(id, user);
        Map<Integer, SpotEntity> bySeq = byKey(spots.findByInspectionOrderByValueSeq(inspection), s -> s.value().seq());
        for (Spot spot : request) {
            SpotEntity entity = bySeq.computeIfAbsent(spot.seq(), seq -> new SpotEntity(inspection));
            entity.setValue(spot);
            spots.save(entity);
        }
    }

    @Transactional
    public void saveObservations(UUID id, List<Observation> request, AppUser user) {
        InspectionEntity inspection = writable(id, user);
        Map<Integer, SpotEntity> bySeq = byKey(spots.findByInspectionOrderByValueSeq(inspection), s -> s.value().seq());
        Map<Integer, DeviceObsEntity> byDevice = byDevice(inspection);
        for (Observation observation : request) {
            for (Measurement measurement : observation.measurements()) {
                check(measurement, observation.deviceId(), bySeq);
            }
            DeviceObsEntity entity = byDevice.computeIfAbsent(observation.deviceId(),
                    device -> new DeviceObsEntity(inspection));
            entity.setValue(observation);
            devices.save(entity);
        }
        inspection.setBands(byDevice.values().stream().map(DeviceObsEntity::value)
                .filter(device -> !device.measurements().isEmpty())
                .map(Observation::band).distinct().sorted().toList());
    }

    @Transactional
    public void saveEstimates(UUID id, List<Estimate> request, AppUser user) {
        InspectionEntity inspection = writable(id, user);
        Map<Integer, SpotEntity> bySeq = byKey(spots.findByInspectionOrderByValueSeq(inspection), s -> s.value().seq());
        Map<Integer, DeviceObsEntity> byDevice = byDevice(inspection);
        Map<Integer, EstimateEntity> located = byKey(estimates.findByInspection(inspection), EstimateEntity::deviceId);
        for (Estimate estimate : request) {
            DeviceObsEntity device = byDevice.get(estimate.deviceId());
            if (device == null) {
                throw ApiException.badRequest("device_id: " + estimate.deviceId() + "번 기기를 먼저 올려야 합니다");
            }
            requireSpot(estimate.fromSpot(), bySeq);
            EstimateEntity entity = located.computeIfAbsent(estimate.deviceId(), key -> new EstimateEntity(device));
            entity.setValue(estimate);
            estimates.save(entity);
        }
    }

    // ---------------------------------------------------------------- 보기: 점검한 사람과 관리자

    @Transactional(readOnly = true)
    public List<InspectionSummary> list(Long roomId, AppUser user) {
        List<InspectionEntity> found = inspections.search(roomId, user.isAdmin() ? null : user.id());
        Map<UUID, Long> cameras = devices.countCameras(found).stream().collect(Collectors.toMap(
                DeviceObsRepository.CameraCount::inspectionId, DeviceObsRepository.CameraCount::count));
        return found.stream().map(i -> new InspectionSummary(i.id(), i.startedAt().toEpochMilli(), endedAt(i),
                i.status(), i.bands(), i.room().toJson(), inspector(i), i.receiver().toJson().serial(),
                cameras.getOrDefault(i.id(), 0L))).toList();
    }

    @Transactional(readOnly = true)
    public InspectionDetail detail(UUID id, AppUser user) {
        InspectionEntity i = readable(id, user);
        return new InspectionDetail(i.id(), i.startedAt().toEpochMilli(), endedAt(i), i.status(), i.bands(),
                i.room().toJson(), inspector(i), i.receiver().toJson(), i.model(), i.calibration(),
                i.outlineS3Key() != null,
                spots.findByInspectionOrderByValueSeq(i).stream().map(SpotEntity::value).toList(),
                devices.findByInspectionOrderByValueDeviceId(i).stream().map(DeviceObsEntity::value).toList(),
                estimates.findByInspection(i).stream().map(EstimateEntity::value).toList());
    }

    @Transactional(readOnly = true)
    public Outline outline(UUID id, AppUser user) {
        String key = readable(id, user).outlineS3Key();
        if (key == null) {
            throw ApiException.notFound("방 윤곽을 올리지 않은 점검입니다");
        }
        return json.readValue(files.get(key), Outline.class);
    }

    // ----------------------------------------------------------------

    private InspectionEntity readable(UUID id, AppUser user) {
        InspectionEntity inspection = inspections.findById(id).orElseThrow(InspectionService::missing);
        if (!user.isAdmin()) {
            requireOwner(inspection, user);
        }
        return inspection;
    }

    private InspectionEntity writable(UUID id, AppUser user) {
        InspectionEntity inspection = inspections.findLockedById(id).orElseThrow(InspectionService::missing);
        requireOwner(inspection, user);
        return inspection;
    }

    private static void requireOwner(InspectionEntity inspection, AppUser user) {
        if (!inspection.user().id().equals(user.id())) {
            throw ApiException.forbidden("다른 사람의 점검입니다");
        }
    }

    private static ApiException missing() {
        return ApiException.notFound("없는 점검입니다");
    }

    private static void check(Measurement measurement, int deviceId, Map<Integer, SpotEntity> bySeq) {
        String name = "measurements: " + measurement.measureId() + "번 측정의 ";
        if (measurement.deviceId() != deviceId) {
            throw ApiException.badRequest(name + "device_id가 그 기기의 번호와 다릅니다");
        }
        if (measurement.state() == Measurement.State.failed && measurement.failReason() == null) {
            throw ApiException.badRequest(name + "fail_reason이 없습니다");
        }
        requireSpot(measurement.spot(), bySeq);
    }

    private static void requireSpot(int seq, Map<Integer, SpotEntity> bySeq) {
        if (!bySeq.containsKey(seq)) {
            throw ApiException.badRequest("spot: " + seq + "번 자리를 먼저 올려야 합니다");
        }
    }

    private Map<Integer, DeviceObsEntity> byDevice(InspectionEntity inspection) {
        return byKey(devices.findByInspectionOrderByValueDeviceId(inspection), d -> d.value().deviceId());
    }

    private static <T> Map<Integer, T> byKey(List<T> rows, Function<T, Integer> key) {
        return rows.stream().collect(Collectors.toMap(key, Function.identity()));
    }

    private static Long endedAt(InspectionEntity inspection) {
        return inspection.endedAt() == null ? null : inspection.endedAt().toEpochMilli();
    }

    private static Inspector inspector(InspectionEntity inspection) {
        return new Inspector(inspection.user().id(), inspection.user().email());
    }
}
