package org.sky.service.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.sky.service.service.NotificationService;

import java.util.regex.Pattern;

@Slf4j
public class SmsNotification implements NotificationService {
    // +7 или 8, затем ровно 10 цифр
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+7|8)\\d{10}$");

    @Override
    public void sendNotification(String message, String recipient) {
        String phone = recipient == null ? "" : recipient.replaceAll("[\\s\\-()]", "");
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new IllegalArgumentException("Некорректный номер телефона: " + recipient);
        }
        log.info("[SMS] -> {}: {}", phone, message);
    }
}
