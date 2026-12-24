package io.github.detecam.room;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<RoomEntity, Long> {
    Optional<RoomEntity> findByNameAndSpaceAndSize(String name, Space space, Double[] size);

    List<RoomEntity> findAllByOrderByNameAscIdAsc();
}
