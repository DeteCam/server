package io.github.detecam.inspection;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

interface InspectionRepository extends JpaRepository<InspectionEntity, UUID> {
    /** 같은 점검에 두 요청이 함께 오면 하나씩 차례로 처리하게 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InspectionEntity> findLockedById(UUID id);

    /** 비워 둔(null) 조건은 보지 않는다. */
    @Query("""
            select i from InspectionEntity i join fetch i.room r join fetch i.user u join fetch i.receiver
            where (:roomId is null or r.id = :roomId) and (:userId is null or u.id = :userId)
            order by i.startedAt desc, i.id""")
    List<InspectionEntity> search(Long roomId, UUID userId);
}
