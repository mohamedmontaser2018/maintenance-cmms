package com.cmms.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Notification hook for state-changing events (work order assigned,
 * PM auto-generated, sync conflict detected). A real deployment would plug
 * push/SMS/email in here; for this project the channel is a structured log
 * line so the hook point in each service is real and exercised, without
 * pulling in an external push/mail dependency the portfolio can't actually
 * test against.
 */
@Slf4j
@Service
public class NotificationService {

    public void notifyUser(Long userId, String subject, String message) {
        log.info("[notification] to_user={} subject=\"{}\" message=\"{}\"", userId, subject, message);
    }
}
