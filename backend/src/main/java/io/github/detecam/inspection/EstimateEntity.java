package io.github.detecam.inspection;

import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/** JSON은 기기를 device_id로 가리키고 표는 device_obs의 id로 가리켜서, 다른 표와 달리 값을 하나씩 옮긴다. */
@Entity
@Table(name = "estimate")
class EstimateEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY)
    private DeviceObsEntity deviceObs;
    private Double x;
    private Double y;
    private Double z;
    private Double azimuth;
    private Double elevation;
    private Integer fromSpot;
    @JdbcTypeCode(SqlTypes.JSON)
    private Estimate.Zone zone;
    @Column(name = "map_spread_m")
    private Double mapSpreadM;
    @Enumerated(EnumType.STRING)
    private Confidence confidence;
    @JdbcTypeCode(SqlTypes.JSON)
    private List<Point> suspectDesks;
    private String methodVer;
    @Enumerated(EnumType.STRING)
    private Estimate.Confirmed confirmed;
    private Double[] foundXyz;
    private String note;

    protected EstimateEntity() {
    }

    EstimateEntity(DeviceObsEntity deviceObs) {
        this.deviceObs = deviceObs;
    }

    int deviceId() {
        return deviceObs.value().deviceId();
    }

    void setValue(Estimate value) {
        x = value.x();
        y = value.y();
        z = value.z();
        azimuth = value.azimuth();
        elevation = value.elevation();
        fromSpot = value.fromSpot();
        zone = value.zone();
        mapSpreadM = value.mapSpreadM();
        confidence = value.confidence();
        suspectDesks = value.suspectDesks();
        methodVer = value.methodVer();
        confirmed = value.confirmed();
        foundXyz = value.foundXyz() == null ? null : value.foundXyz().toArray(Double[]::new);
        note = value.note();
    }

    Estimate value() {
        return new Estimate(deviceId(), x, y, z, azimuth, elevation, fromSpot, zone, mapSpreadM, confidence,
                suspectDesks, methodVer, confirmed, foundXyz == null ? null : List.of(foundXyz), note);
    }
}
