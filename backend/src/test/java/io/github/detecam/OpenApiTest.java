package io.github.detecam;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * 앱과 웹은 저장소의 openapi.json에서 코드를 만든다. 서버가 실제로 받는 것과 다르면 시험이 깨진다.
 * API를 바꿨으면 ./mvnw test -Dtest=OpenApiTest -Dopenapi.write=true로 파일을 다시 쓴다.
 */
@ServerTest
class OpenApiTest {
    private static final Path FILE = Path.of("../openapi.json");

    @Autowired
    private MockMvc server;

    @Test
    void theFileInTheRepositoryIsWhatTheServerDoes() throws Exception {
        String served = server.perform(MockMvcRequestBuilders.get("/v3/api-docs"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonMapper mapper = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
        String document = mapper.writeValueAsString(mapper.readTree(served)).replace("\r\n", "\n") + "\n";
        if (Boolean.getBoolean("openapi.write")) {
            Files.writeString(FILE, document);
        }
        assertThat(mapper.readTree(Files.readString(FILE))).isEqualTo(mapper.readTree(document));
    }
}
