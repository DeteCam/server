package io.github.detecam.room;

import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "room")
public class RoomEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @Enumerated(EnumType.STRING)
    private Space space;
    private Double[] size;

    protected RoomEntity() {
    }

    RoomEntity(String name, Space space, Double[] size) {
        this.name = name;
        this.space = space;
        this.size = size;
    }

    public Room toJson() {
        return new Room(id, name, space, List.of(size));
    }
}
