package io.github.detecam.inspection;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import io.github.detecam.auth.AppUser;
import io.github.detecam.receiver.ReceiverEntity;
import io.github.detecam.room.RoomEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "inspection")
class InspectionEntity {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    private RoomEntity room;
    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser user;
    @ManyToOne(fetch = FetchType.LAZY)
    private ReceiverEntity receiver;
    @JdbcTypeCode(SqlTypes.JSON)
    private ModelVersion model;
    @JdbcTypeCode(SqlTypes.JSON)
    private List<Calibration> calibration;
    @Column(name = "outline_s3_key")
    private String outlineS3Key;
    private Instant startedAt;
    private Instant endedAt;
    private String[] bands = {};
    @Enumerated(EnumType.STRING)
    private Status status = Status.open;

    /** 진행 중, 마침, 그만둠. */
    enum Status {
        open, done, aborted
    }

    protected InspectionEntity() {
    }

    InspectionEntity(UUID id, RoomEntity room, AppUser user, ReceiverEntity receiver, ModelVersion model,
            List<Calibration> calibration, Instant startedAt) {
        this.id = id;
        this.room = room;
        this.user = user;
        this.receiver = receiver;
        this.model = model;
        this.calibration = calibration;
        this.startedAt = startedAt;
    }

    void finish(Status status, Instant endedAt) {
        this.status = status;
        this.endedAt = endedAt;
    }

    void setOutlineS3Key(String key) {
        this.outlineS3Key = key;
    }

    void setBands(List<String> bands) {
        this.bands = bands.toArray(String[]::new);
    }

    UUID id() {
        return id;
    }

    RoomEntity room() {
        return room;
    }

    AppUser user() {
        return user;
    }

    ReceiverEntity receiver() {
        return receiver;
    }

    ModelVersion model() {
        return model;
    }

    List<Calibration> calibration() {
        return calibration;
    }

    String outlineS3Key() {
        return outlineS3Key;
    }

    Instant startedAt() {
        return startedAt;
    }

    Instant endedAt() {
        return endedAt;
    }

    List<String> bands() {
        return List.of(bands);
    }

    Status status() {
        return status;
    }
}
