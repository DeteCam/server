package io.github.detecam.inspection;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface SpotRepository extends JpaRepository<SpotEntity, Long> {
    List<SpotEntity> findByInspectionOrderByValueSeq(InspectionEntity inspection);
}
