package io.github.detecam.inspection;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface DeviceObsRepository extends JpaRepository<DeviceObsEntity, Long> {
    List<DeviceObsEntity> findByInspectionOrderByValueDeviceId(InspectionEntity inspection);

    record CameraCount(UUID inspectionId, long count) {
    }

    /** 점검마다 카메라로 의심한 기기의 수. 하나도 없는 점검은 나오지 않는다. */
    @Query("""
            select new io.github.detecam.inspection.DeviceObsRepository$CameraCount(d.inspection.id, count(d))
            from DeviceObsEntity d where d.inspection in :inspections and d.value.judged = camera
            group by d.inspection.id""")
    List<CameraCount> countCameras(List<InspectionEntity> inspections);
}
