package io.github.detecam;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** 폰이 보낸 시각. 밀리초 대신 초를 보내면 1970년이 되므로, 2020년부터 2099년까지만 받아 그런 실수를 알린다. */
@Min(1577836800000L)
@Max(4102444799999L)
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface PhoneTime {
    String message() default "1970년부터의 밀리초여야 합니다(2020년에서 2099년 사이)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
