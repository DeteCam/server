package io.github.detecam.inspection;

import static io.github.detecam.TestApi.fake;
import static io.github.detecam.TestApi.json;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import io.github.detecam.ServerTest;
import io.github.detecam.TestApi;
import io.github.detecam.TestApi.Answer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.util.RawValue;

/** 점검 올리기(FR-2): 올린 이름과 값이 그대로 돌아오고, 몇 번을 보내도 하나만 생긴다. */
@ServerTest
class UploadTest {
    @Autowired
    private TestApi api;
    private String token;

    @BeforeEach
    void login() {
        token = api.login(ServerTest.INSPECTOR);
    }

    @ParameterizedTest
    @ValueSource(strings = {"lodging_one_camera.json", "exam_one_camera.json", "failed_measurements.json"})
    void whatThePhoneSendsComesBackUnchanged(String file) {
        ObjectNode sent = fake(file);
        String path = api.upload(token, sent);
        JsonNode got = api.get(token, path).body();
        for (String list : new String[] {"spots", "estimates"}) {
            assertThat(got.get(list)).as(list).isEqualTo(sent.get(list));
        }
        // 기기는 device_id 차례로 돌려준다. 올린 차례(카메라 확률)와 다를 수 있다
        assertThat(got.get("observations")).containsExactlyInAnyOrderElementsOf(sent.get("observations"));
        assertThat(got.get("calibration")).isEqualTo(sent.at("/inspection/calibration"));
        assertThat(got.path("model")).isEqualTo(sent.at("/inspection/model").isNull()
                ? got.path("없는 필드") : sent.at("/inspection/model"));
        assertThat(got.at("/receiver/serial")).isEqualTo(sent.at("/inspection/serial"));
        assertThat(got.at("/receiver/firmware")).isEqualTo(sent.at("/inspection/firmware"));
        assertThat(got.get("phone_time_ms")).isEqualTo(sent.at("/inspection/phone_time_ms"));
        assertThat(got.get("ended_at")).isEqualTo(sent.at("/finish/ended_at"));
        assertThat(got.get("status")).isEqualTo(sent.at("/finish/status"));
        assertThat(got.at("/room/name")).isEqualTo(sent.at("/room/name"));
        assertThat(got.at("/room/size")).isEqualTo(sent.at("/room/size"));
        assertThat(got.get("bands")).isEqualTo(json("{\"bands\": [\"2.4\"]}").get("bands"));
        assertThat(api.get(token, path + "/outline").body()).isEqualTo(sent.get("outline"));
    }

    /** 앱과 수신기의 API 필드 문서에 적힌 예시 값. */
    @Test
    void theExamplesOfTheFieldDocumentComeBackUnchanged() {
        ObjectNode sent = fake("lodging_one_camera.json");
        ObjectNode spot = json("""
                {"seq": 2, "x": 0.42, "y": 1.10, "z": 0.95, "yaw": 92.0, "pitch": 0.6, "roll": -0.4,
                 "pose_error": {"xy": 0.05, "z": 0.025, "yaw": 1.5, "tilt": 1.0},
                 "kind": "furniture", "surface": "dielectric"}""");
        ObjectNode device = json("""
                {"device_id": 3, "band": "2.4", "channel": 6, "oui": "ab:cd:ef", "mac_hash": "5f2c9e01b7d4a833",
                 "pps": 28.4, "features": [0.93, 0.93], "camera_prob": 0.91, "judged": "camera",
                 "reasons": ["올림 위주"], "csi_available": true,
                 "measurements": [{"measure_id": 1, "spot": 2, "device_id": 3, "state": "failed",
                                   "fail_reason": "few_packets"}]}""");
        ObjectNode result = json("""
                {"device_id": 3, "x": 2.31, "y": 3.02, "z": 2.20, "azimuth": 41.0, "elevation": 12.5, "from_spot": 2,
                 "zone": {"min": [1.9, 2.6, 1.8], "max": [2.7, 3.4, 2.5]}, "map_spread_m": 0.21,
                 "confidence": "high", "suspect_desks": [], "method_ver": "0.1.0"}""");
        sent.putArray("spots").add(spot);
        sent.putArray("observations").add(device);
        sent.putArray("estimates").add(result);
        JsonNode got = api.get(token, api.upload(token, sent)).body();
        assertThat(got.at("/spots/0")).isEqualTo(spot);
        assertThat(got.at("/observations/0")).isEqualTo(device);
        assertThat(got.at("/estimates/0")).isEqualTo(result);
    }

    @Test
    void sendingEverythingTwiceLeavesOneOfEach() {
        ObjectNode fake = fake("lodging_one_camera.json");
        String path = api.upload(token, fake);
        JsonNode first = api.get(token, path).body();
        assertThat(api.upload(token, fake)).isEqualTo(path);
        assertThat(api.get(token, path).body()).isEqualTo(first);
        assertThat(api.get(token, "/inspections?room_id=" + first.at("/room/id")).body()).hasSize(1);
    }

    @Test
    void theSameRequestAtTheSameMomentLeavesOneInspection() throws Exception {
        ObjectNode fake = fake("lodging_one_camera.json");
        ObjectNode inspection = (ObjectNode) fake.get("inspection");
        inspection.put("serial", "DC-" + UUID.randomUUID().toString().substring(0, 8));
        List<Answer> rooms = atOnce(() -> api.post(token, "/rooms", fake.get("room")));
        assertThat(rooms).extracting(Answer::status).containsOnly(200);
        assertThat(rooms).extracting(Answer::body).containsOnly(rooms.getFirst().body());

        JsonNode room = rooms.getFirst().body().get("id");
        inspection.set("room_id", room);
        assertThat(atOnce(() -> api.post(token, "/inspections", inspection)))
                .extracting(Answer::status).containsOnly(200);
        assertThat(api.get(token, "/inspections?room_id=" + room).body()).hasSize(1);

        String spots = "/inspections/" + inspection.get("inspection_id").asString() + "/spots";
        ObjectNode body = json("{}");
        body.set("spots", fake.get("spots"));
        assertThat(atOnce(() -> api.post(token, spots, body))).extracting(Answer::status).containsOnly(204);
    }

    @Test
    void anInspectionIsOpenUntilItIsFinished() {
        ObjectNode fake = fake("lodging_one_camera.json");
        ObjectNode inspection = (ObjectNode) fake.get("inspection");
        inspection.set("room_id", api.post(token, "/rooms", fake.get("room")).body().get("id"));
        api.post(token, "/inspections", inspection);
        String path = "/inspections/" + inspection.get("inspection_id").asString();
        assertThat(api.get(token, path).body().get("status").asString()).isEqualTo("open");
        assertThat(api.get(token, path + "/outline").status()).isEqualTo(404);
        assertThat(api.put(token, path, json("{\"status\": \"open\", \"ended_at\": 1798020840000}")).status())
                .isEqualTo(400);
        api.put(token, path, json("{\"status\": \"aborted\", \"ended_at\": 1798020840000}"));
        assertThat(api.get(token, path).body().get("status").asString()).isEqualTo("aborted");
    }

    @Test
    void aSpotOrDeviceThatWasNotSentIsRefused() {
        String path = api.upload(token, fake("lodging_one_camera.json"));
        JsonNode estimates = api.get(token, path).body().get("estimates");
        ObjectNode body = json("{}");
        body.set("estimates", estimates);
        ((ObjectNode) estimates.get(0)).put("device_id", 99);
        Answer refused = api.post(token, path + "/estimates", body);
        assertThat(refused.status()).isEqualTo(400);
        assertThat(refused.message()).contains("99번 기기");
    }

    /** 받아 두면 DB에서 터지거나 웹 화면과 앱이 읽지 못하는 값, 짐작해서 바꿔야 하는 값. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "observations | pps           | 1e999",
            "observations | pps           | \"Infinity\"",
            "observations | features      | [\"NaN\"]",
            "observations | features      | [1e999]",
            "observations | reasons       | [\"a\\u0000b\"]",
            "observations | judged        | 0",
            "observations | csi_available | 7",
            "observations | channel       | 6.5",
            "estimates    | map_spread_m  | 1e999",
            "estimates    | note          | \"a\\u0000b\"",
            "spots        | seq           | 2.7",
            "spots        | seq           | \"1\"",
            "spots        | x             | \"0.5\""})
    void aValueThatCannotBeKeptAsItIsIsRefused(String list, String field, String value) {
        ObjectNode fake = fake("lodging_one_camera.json");
        String path = api.upload(token, fake);
        JsonNode before = api.get(token, path).body();
        ((ObjectNode) fake.get(list).get(0)).putRawValue(field, new RawValue(value));
        ObjectNode body = json("{}");
        body.set(list, fake.get(list));
        Answer refused = api.post(token, path + "/" + list, body);
        assertThat(refused.status()).isEqualTo(400);
        assertThat(refused.message()).startsWith(list + "[0]." + field);
        assertThat(api.get(token, path).body()).isEqualTo(before);
    }

    @ParameterizedTest
    @ValueSource(longs = {1798020000L, 9_000_000_000_000_000L})
    void aTimeThatIsNotInMillisecondsIsRefused(long time) {
        ObjectNode fake = fake("lodging_one_camera.json");
        String path = api.upload(token, fake);
        ObjectNode finish = json("{\"status\": \"done\"}").put("ended_at", time);
        assertThat(api.put(token, path, finish).message()).startsWith("ended_at: ").contains("밀리초");
        ObjectNode inspection = ((ObjectNode) fake.get("inspection")).put("phone_time_ms", time);
        inspection.put("inspection_id", UUID.randomUUID().toString()).put("room_id", 1);
        assertThat(api.post(token, "/inspections", inspection).message()).startsWith("phone_time_ms: ");
    }

    @Test
    void aRequestOverTwoMegabytesIsRefused() {
        Answer refused = api.login("a@example.com", "x".repeat(2_000_001));
        assertThat(refused.status()).isEqualTo(413);
        assertThat(refused.error()).isEqualTo("too_large");
    }

    private static <T> List<T> atOnce(Callable<T> request) throws Exception {
        try (ExecutorService phones = Executors.newFixedThreadPool(8)) {
            List<Future<T>> answers = phones.invokeAll(IntStream.range(0, 8).mapToObj(i -> request).toList());
            return answers.stream().map(Future::resultNow).toList();
        }
    }
}
