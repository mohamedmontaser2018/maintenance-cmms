package com.cmms.integration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LoggingPushNotificationGateway implements PushNotificationGateway {

    @Override
    public void sendWorkOrderAssigned(Long technicianUserId, Long workOrderId, String woNumber) {
        log.info("[integration] would push 'work order {} assigned' to technician {}", woNumber, technicianUserId);
    }
}
