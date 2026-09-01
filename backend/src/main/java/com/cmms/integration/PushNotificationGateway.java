package com.cmms.integration;

/**
 * Seam for an outbound mobile push notification provider (e.g. FCM/APNs) -
 * used to nudge a technician's device when a new work order is assigned or a
 * PM work order auto-generates from a meter reading. Out of scope for this
 * build's actual push delivery, but the interface documents where that
 * integration would attach without requiring callers to know about it.
 */
public interface PushNotificationGateway {
    void sendWorkOrderAssigned(Long technicianUserId, Long workOrderId, String woNumber);
}
