package io.github.detecam.receiver;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "receiver")
public class ReceiverEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String serial;
    private String hwRev;
    @JdbcTypeCode(SqlTypes.JSON)
    private Firmware firmware;

    protected ReceiverEntity() {
    }

    ReceiverEntity(String serial) {
        this.serial = serial;
    }

    void setFirmware(Firmware firmware) {
        this.firmware = firmware;
    }

    public Receiver toJson() {
        return new Receiver(serial, hwRev, firmware);
    }
}
