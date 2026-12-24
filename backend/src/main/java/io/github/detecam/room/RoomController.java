package io.github.detecam.room;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.detecam.NoMacAddress;
import io.github.detecam.SameRequestTwice;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Tag(name = "방")
@RestController
@RequestMapping("/api/v1/rooms")
class RoomController {
    private final RoomRepository rooms;

    RoomController(RoomRepository rooms) {
        this.rooms = rooms;
    }

    /** 좌석 배치도는 받지 않는다(R10). */
    record NewRoom(@NotBlank @Size(max = 100) @NoMacAddress String name, @NotNull Space space,
                   @NotNull @Size(min = 3, max = 3) List<@NotNull @Positive @Max(100) Double> size) {
    }

    @Operation(summary = "방 만들기", description = "이름, 공간 종류, 크기가 모두 같은 방이 있으면 새로 만들지 않고 그 방을 준다.")
    @PostMapping
    Room createRoom(@Valid @RequestBody NewRoom room) {
        Double[] size = room.size().toArray(Double[]::new);
        return SameRequestTwice.handle(() -> rooms.findByNameAndSpaceAndSize(room.name(), room.space(), size)
                .orElseGet(() -> rooms.save(new RoomEntity(room.name(), room.space(), size)))).toJson();
    }

    @Operation(summary = "방 목록")
    @GetMapping
    List<Room> listRooms() {
        return rooms.findAllByOrderByNameAscIdAsc().stream().map(RoomEntity::toJson).toList();
    }
}
