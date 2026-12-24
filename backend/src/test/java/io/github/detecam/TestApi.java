package io.github.detecam;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** 시험에서 폰과 웹이 하는 일: 로그인하고, 요청을 보내고, 가짜 점검을 앱의 차례대로 올린다. */
@TestComponent
public class TestApi {
    /** 이름을 바꾸지 않는 JSON 도구. 서버의 설정이 틀려도 시험이 따라 틀리지 않는다. */
    private static final JsonMapper JSON = JsonMapper.shared();

    @Autowired
    private MockMvc server;

    public record Answer(int status, JsonNode body) {
        public String error() {
            return body.path("error").asString();
        }

        public String message() {
            return body.path("message").asString();
        }
    }

    public static ObjectNode json(String text) {
        return (ObjectNode) JSON.readTree(text);
    }

    public String login(String email) {
        return login(email, ServerTest.PASSWORD).body().path("access_token").asString();
    }

    public Answer login(String email, String password) {
        ObjectNode body = JSON.createObjectNode().put("email", email).put("password", password);
        return send(null, HttpMethod.POST, "/auth/login", body);
    }

    public Answer get(String token, String path) {
        return send(token, HttpMethod.GET, path, null);
    }

    public Answer post(String token, String path, JsonNode body) {
        return send(token, HttpMethod.POST, path, body);
    }

    public Answer put(String token, String path, JsonNode body) {
        return send(token, HttpMethod.PUT, path, body);
    }

    public Answer send(String token, HttpMethod method, String path, JsonNode body) {
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.request(method, "/api/v1" + path);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(JSON.writeValueAsBytes(body));
        }
        try {
            MockHttpServletResponse response = server.perform(request).andReturn().getResponse();
            String text = response.getContentAsString(StandardCharsets.UTF_8);
            return new Answer(response.getStatus(), JSON.readTree(text.isEmpty() ? "null" : text));
        } catch (Exception e) {
            throw new IllegalStateException(method + " " + path, e);
        }
    }

    /** fake_inspections 폴더의 점검. 시험끼리 섞이지 않게 점검 번호와 방 이름을 새로 붙인다. */
    public static ObjectNode fake(String file) {
        try {
            ObjectNode inspection = json(Files.readString(Path.of("../fake_inspections", file)));
            inspection.withObject("inspection").put("inspection_id", UUID.randomUUID().toString());
            inspection.withObject("room").put("name", "시험 " + UUID.randomUUID());
            return inspection;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 앱이 올리는 차례대로 모두 올린다. 점검의 주소 /inspections/{id}를 돌려준다. */
    public String upload(String token, ObjectNode fake) {
        JsonNode room = accepted(post(token, "/rooms", fake.get("room")));
        ObjectNode inspection = ((ObjectNode) fake.get("inspection")).deepCopy();
        accepted(post(token, "/inspections", inspection.set("room_id", room.get("id"))));
        String path = "/inspections/" + inspection.get("inspection_id").asString();
        accepted(put(token, path + "/outline", fake.get("outline")));
        for (String list : new String[] {"spots", "observations", "estimates"}) {
            accepted(post(token, path + "/" + list, JSON.createObjectNode().set(list, fake.get(list))));
        }
        accepted(put(token, path, fake.get("finish")));
        return path;
    }

    private static JsonNode accepted(Answer answer) {
        if (answer.status() >= 300) {
            throw new AssertionError(answer);
        }
        return answer.body();
    }
}
