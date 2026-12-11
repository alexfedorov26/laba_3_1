package org.sky.service.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.sky.service.service.NotificationService;

/** Уведомления по email. Логгер log создаётся Lombok-аннотацией @Slf4j. */
@Slf4j
public class EmailNotification implements NotificationService {
    @Override
    public void sendNotification(String message, String recipient) {
        log.info("[EMAIL] -> {}: {}", recipient, message);
    }
}
