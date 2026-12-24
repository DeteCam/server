package io.github.detecam.inspection;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface EstimateRepository extends JpaRepository<EstimateEntity, Long> {
    @Query("""
            select e from EstimateEntity e join fetch e.deviceObs d
            where d.inspection = :inspection order by d.value.deviceId""")
    List<EstimateEntity> findByInspection(InspectionEntity inspection);
}
