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
@Table(name = "spot")
class SpotEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private InspectionEntity inspection;
    @Embedded
    private Spot value;

    protected SpotEntity() {
    }

    SpotEntity(InspectionEntity inspection) {
        this.inspection = inspection;
    }

    Spot value() {
        return value;
    }

    void setValue(Spot value) {
        this.value = value;
    }
}
