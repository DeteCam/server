package io.github.detecam.receiver;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReceiverRepository extends JpaRepository<ReceiverEntity, Long> {
    Optional<ReceiverEntity> findBySerial(String serial);

    /** 처음 보는 일련번호면 새로 등록한다. 관리자가 미리 등록하지 않아도 점검을 올릴 수 있다. */
    default ReceiverEntity register(String serial, Firmware firmware) {
        ReceiverEntity receiver = findBySerial(serial).orElseGet(() -> new ReceiverEntity(serial));
        receiver.setFirmware(firmware);
        return save(receiver);
    }
}
