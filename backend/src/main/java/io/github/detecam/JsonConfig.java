package io.github.detecam;

import java.util.List;

import org.hibernate.cfg.MappingSettings;
import org.hibernate.type.format.jackson.Jackson3JsonFormatMapper;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.github.detecam.ApiErrors.ErrorBody;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import tools.jackson.databind.json.JsonMapper;

/** API, DB의 json 열, OpenAPI 문서가 모두 같은 필드 이름(pose_error 꼴)을 쓰게 한다. */
@Configuration
class JsonConfig {
    @Bean
    HibernatePropertiesCustomizer jsonColumns(JsonMapper mapper) {
        return properties -> properties.put(MappingSettings.JSON_FORMAT_MAPPER, new Jackson3JsonFormatMapper(mapper));
    }

    @Bean
    ModelResolver openApiNames(JsonMapper mapper) {
        return new ModelResolver(mapper);
    }

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("DeteCam 서버 API").version("1")
                        .description("필드의 이름과 단위는 앱 ↔ 수신기 API 필드 문서와 같다. 길이는 m, 각도는 도(°)다."))
                .servers(List.of(new Server().url("/")))
                .components(new Components().addSecuritySchemes("token",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("token"));
    }

    /** 오류로 답할 수 있는 상태 코드를 모든 주소에 적는다. */
    @Bean
    OpenApiCustomizer openApiErrors() {
        return api -> {
            ModelConverters.getInstance().read(ErrorBody.class).forEach(api.getComponents()::addSchemas);
            api.getPaths().forEach((path, item) -> item.readOperations().forEach(operation -> {
                addErrors(operation, List.of("400", "401"));
                if (operation.getRequestBody() != null) {
                    addErrors(operation, List.of("413"));
                }
                if (path.endsWith("/auth/login")) {
                    addErrors(operation, List.of("429"));
                }
                if (path.contains("{id}")) {
                    addErrors(operation, List.of("403", "404"));
                }
            }));
        };
    }

    private static void addErrors(Operation operation, List<String> statuses) {
        Content content = new Content().addMediaType("application/json",
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErrorBody")));
        for (String status : statuses) {
            String meaning = switch (status) {
                case "400" -> "요청이 잘못됨(bad_request)";
                case "401" -> "로그인이 필요함(unauthorized)";
                case "403" -> "다른 사람의 점검(forbidden)";
                case "413" -> "요청이 2 MB보다 큼(too_large)";
                case "429" -> "로그인을 너무 많이 틀림(too_many_requests)";
                default -> "없음(not_found)";
            };
            operation.getResponses().addApiResponse(status, new ApiResponse().description(meaning).content(content));
        }
    }
}
