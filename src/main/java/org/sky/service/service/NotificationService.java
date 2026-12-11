package org.sky.service.service;

/** Контракт сервиса уведомлений. */
public interface NotificationService {
    void sendNotification(String message, String recipient);
}
