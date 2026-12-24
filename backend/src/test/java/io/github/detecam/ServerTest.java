package io.github.detecam;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

/** 서버 전체를 진짜 PostgreSQL 16에 붙여 시험한다. Docker가 켜져 있어야 한다. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {
        "detecam.jwt-secret=test-only-secret-test-only-secret",
        "detecam.storage-folder=target/test-data",
        "detecam.admin.email=" + ServerTest.ADMIN, "detecam.admin.password=" + ServerTest.PASSWORD,
        "detecam.inspector.email=" + ServerTest.INSPECTOR, "detecam.inspector.password=" + ServerTest.PASSWORD})
@AutoConfigureMockMvc
@Import({TestDatabase.class, TestApi.class})
public @interface ServerTest {
    String ADMIN = "admin@example.com";
    String INSPECTOR = "inspector@example.com";
    String PASSWORD = "test-only-password";
}
