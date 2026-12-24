package io.github.detecam.inspection;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "device_obs")
class DeviceObsEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private InspectionEntity inspection;
    @Embedded
    private Observation value;

    protected DeviceObsEntity() {
    }

    DeviceObsEntity(InspectionEntity inspection) {
        this.inspection = inspection;
    }

    Observation value() {
        return value;
    }

    void setValue(Observation value) {
        this.value = value;
    }
}
