package io.github.detecam;

import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import jakarta.validation.constraints.NotNull;
import tools.jackson.core.JacksonException;
import tools.jackson.core.exc.StreamConstraintsException;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

/** 모든 오류를 수신기의 API와 같은 모양 {"error": ..., "message": ...}로 답한다. */
@RestControllerAdvice
public class ApiErrors extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiErrors.class);

    /** error는 프로그램이 읽는 이름, message는 사람이 읽는 설명이다. */
    public record ErrorBody(@NotNull String error, @NotNull String message) {
        public static ErrorBody of(HttpStatusCode status, String message) {
            String name = switch (status.value()) {
                case 401 -> "unauthorized";
                case 403 -> "forbidden";
                case 404 -> "not_found";
                case 413 -> "too_large";
                case 429 -> "too_many_requests";
                default -> status.is4xxClientError() ? "bad_request" : "internal";
            };
            return new ErrorBody(name, message);
        }
    }

    @ExceptionHandler
    ResponseEntity<ErrorBody> refused(ApiException e) {
        return ResponseEntity.status(e.status()).body(ErrorBody.of(e.status(), e.getMessage()));
    }

    @ExceptionHandler
    ResponseEntity<ErrorBody> unexpected(Exception e) {
        log.error("요청을 처리하지 못했다", e);
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        return ResponseEntity.status(status).body(ErrorBody.of(status, "서버에 문제가 생겼습니다"));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> jsonName(error.getField()) + ": " + error.getDefaultMessage())
                .sorted().limit(5).collect(Collectors.joining(", "));
        return ResponseEntity.status(status).body(ErrorBody.of(status, message));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (e.getCause() instanceof StreamConstraintsException) {
            HttpStatus tooLarge = HttpStatus.CONTENT_TOO_LARGE;
            return ResponseEntity.status(tooLarge).body(ErrorBody.of(tooLarge, "요청이 너무 큽니다"));
        }
        String message = e.getCause() instanceof JacksonException cause ? unreadable(cause) : "본문이 없습니다";
        return ResponseEntity.status(status).body(ErrorBody.of(status, message));
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException e, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        return ResponseEntity.status(status).body(ErrorBody.of(status, e.getPropertyName() + ": 받을 수 없는 값입니다"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        return ResponseEntity.status(status).headers(headers).body(ErrorBody.of(status, e.getMessage()));
    }

    private static String unreadable(JacksonException e) {
        if (!(e instanceof DatabindException)) {
            return "JSON 형식이 아닙니다";
        }
        String where = path(e.getPath());
        if (e instanceof UnrecognizedPropertyException) {
            return where + ": 모르는 필드입니다";
        }
        if (e instanceof InvalidFormatException wrong && wrong.getTargetType().isEnum()) {
            return where + ": " + List.of(wrong.getTargetType().getEnumConstants()) + " 가운데 하나여야 합니다";
        }
        return where + ": 받을 수 없는 값입니다";
    }

    private static String path(List<JacksonException.Reference> references) {
        StringBuilder path = new StringBuilder();
        for (JacksonException.Reference reference : references) {
            if (reference.getPropertyName() == null) {
                path.append('[').append(reference.getIndex()).append(']');
            } else {
                path.append(path.isEmpty() ? "" : ".").append(reference.getPropertyName());
            }
        }
        return path.isEmpty() ? "본문" : path.toString();
    }

    /** 자바의 이름 observations[0].macHash를 JSON의 이름 observations[0].mac_hash로 바꾼다. */
    private static String jsonName(String field) {
        return field.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
    }
}
