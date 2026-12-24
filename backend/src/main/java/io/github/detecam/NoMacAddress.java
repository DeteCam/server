package io.github.detecam;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;

/** 글을 자유롭게 적는 필드에 MAC 주소 원본이 섞여 들어오는 것을 막는다(NFR-1). 찾는 꼴은 privacy_check/rules.sql과 같다. */
@Pattern(regexp = "(?s)(?!.*([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2})"
        + "(?!(.*[^0-9A-Fa-f])?[0-9A-Fa-f]{4}\\.[0-9A-Fa-f]{4}\\.[0-9A-Fa-f]{4}([^0-9A-Fa-f].*)?$)"
        + "(?![0-9A-Fa-f]{12}$).*")
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface NoMacAddress {
    String message() default "MAC 주소는 넣을 수 없습니다";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
