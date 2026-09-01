package com.cmms.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Class-level constraint on a maintenance schedule request: a CALENDAR
 * trigger must carry calendarIntervalDays; a METER trigger must carry both
 * meterId and meterThresholdValue.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidScheduleTriggerValidator.class)
public @interface ValidScheduleTrigger {
    String message() default "calendarIntervalDays is required for CALENDAR schedules; meterId and meterThresholdValue are required for METER schedules";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
