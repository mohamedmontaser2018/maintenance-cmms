package com.cmms.validation;

import com.cmms.dto.program.MaintenanceScheduleRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidScheduleTriggerValidator implements ConstraintValidator<ValidScheduleTrigger, MaintenanceScheduleRequest> {

    @Override
    public boolean isValid(MaintenanceScheduleRequest value, ConstraintValidatorContext context) {
        if (value == null || value.triggerType() == null) {
            return true;
        }
        if ("CALENDAR".equalsIgnoreCase(value.triggerType())) {
            return value.calendarIntervalDays() != null;
        }
        if ("METER".equalsIgnoreCase(value.triggerType())) {
            return value.meterId() != null && value.meterThresholdValue() != null;
        }
        return false;
    }
}
