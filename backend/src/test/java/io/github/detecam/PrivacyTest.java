package io.github.detecam;

import static io.github.detecam.TestApi.fake;
import static io.github.detecam.TestApi.json;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import io.github.detecam.TestApi.Answer;
import tools.jackson.databind.node.ObjectNode;

/** 개인정보(NFR-1, R10): MAC 원본, CSI, 좌석 정보가 들어올 자리가 없다. */
@ServerTest
class PrivacyTest {
    /** docs의 specs/001-server-cloud/spec.md 6절에서 1차에 만드는 표와 열. 여기 없는 열이 생기면 시험이 깨진다. */
    private static final Map<String, String> TABLES = Map.of(
            "app_user", "id, email, password_hash, role",
            "receiver", "id, serial, hw_rev, firmware",
            "room", "id, name, space, size",
            "inspection", "id, room_id, user_id, receiver_id, model, calibration, outline_s3_key, started_at, "
                    + "ended_at, bands, status",
            "spot", "id, inspection_id, seq, x, y, z, yaw, pitch, roll, pose_error, kind, surface",
            "device_obs", "id, inspection_id, device_id, band, channel, oui, mac_hash, pps, features, camera_prob, "
                    + "judged, reasons, csi_available, measurements",
            "estimate", "id, device_obs_id, x, y, z, azimuth, elevation, from_spot, zone, map_spread_m, confidence, "
                    + "suspect_desks, method_ver, confirmed, found_xyz, note");

    @Autowired
    private TestApi api;
    @Autowired
    private JdbcTemplate db;

    @Test
    void theTablesHaveExactlyTheColumnsOfTheSpec() {
        Map<String, String> found = db.queryForList("""
                select table_name, string_agg(column_name, ', ' order by ordinal_position) as columns
                from information_schema.columns
                where table_schema = 'public' and table_name <> 'flyway_schema_history' group by table_name""").stream()
                .collect(Collectors.toMap(row -> (String) row.get("table_name"), row -> (String) row.get("columns")));
        assertThat(new TreeMap<>(found)).isEqualTo(new TreeMap<>(TABLES));
    }

    @Test
    void fieldsThatAreNotInTheContractAreRefused() {
        String token = api.login(ServerTest.INSPECTOR);
        ObjectNode fake = fake("exam_one_camera.json");
        String path = api.upload(token, fake);

        ObjectNode desks = ((ObjectNode) fake.get("outline")).deepCopy();
        desks.putArray("desks").addObject().put("x", 1.0).put("y", 1.0).put("z", 0.7);
        assertRefused(api.put(token, path + "/outline", desks), "desks: 모르는 필드입니다");

        for (String field : List.of("address", "csi")) {
            ObjectNode observations = observations(fake);
            ((ObjectNode) observations.at("/observations/0")).put(field, "02:00:00:00:00:01");
            assertRefused(api.post(token, path + "/observations", observations),
                    "observations[0]." + field + ": 모르는 필드입니다");
        }
        assertThat(api.get(token, path + "/outline").body()).isEqualTo(fake.get("outline"));
    }

    @Test
    void aWholeMacAddressIsRefusedInEveryTextField() {
        String token = api.login(ServerTest.INSPECTOR);
        ObjectNode fake = fake("lodging_one_camera.json");
        String path = api.upload(token, fake);
        String mac = "02:00:00:00:00:01";

        ObjectNode oui = observations(fake);
        ((ObjectNode) oui.at("/observations/0")).put("oui", mac);
        assertRefused(api.post(token, path + "/observations", oui), "observations[0].oui");

        ObjectNode hash = observations(fake);
        ((ObjectNode) hash.at("/observations/0")).put("mac_hash", mac);
        assertRefused(api.post(token, path + "/observations", hash), "observations[0].mac_hash");

        ObjectNode reasons = observations(fake);
        ((ObjectNode) reasons.at("/observations/0")).putArray("reasons").add("주소가 " + mac + "인 기기");
        assertRefused(api.post(token, path + "/observations", reasons), "MAC 주소는 넣을 수 없습니다");

        ObjectNode note = json("{}");
        note.set("estimates", fake.get("estimates").deepCopy());
        ((ObjectNode) note.at("/estimates/0")).put("note", "공유기 옆\n02-00-00-00-00-01");
        assertRefused(api.post(token, path + "/estimates", note), "MAC 주소는 넣을 수 없습니다");

        for (String name : List.of(mac, "공유기 0200.0000.0001 옆", "020000000001", "02000000000A")) {
            ObjectNode room = json("{\"space\": \"lodging\", \"size\": [4.4, 5.2, 2.5]}").put("name", name);
            assertRefused(api.post(token, "/rooms", room), "name: MAC 주소는");
        }
        for (String name : List.of("숙소 2026.12.24", "010-1234-5678", "0200000000011")) {
            ObjectNode room = json("{\"space\": \"lodging\", \"size\": [4.4, 5.2, 2.5]}").put("name", name);
            assertThat(api.post(token, "/rooms", room).status()).as(name).isEqualTo(200);
        }
    }

    private static ObjectNode observations(ObjectNode fake) {
        ObjectNode body = json("{}");
        body.set("observations", fake.get("observations").deepCopy());
        return body;
    }

    private static void assertRefused(Answer answer, String why) {
        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("bad_request");
        assertThat(answer.message()).contains(why);
    }
}
