package org.atv.club.service;

import lombok.extern.java.Log;

@Log
public class SmsNotification implements NotificationService {
    @Override
    public void validateRecipient(String recipient) {
        if (recipient == null || !recipient.matches("(\\+7|8)[0-9]{10}")) {
            throw new IllegalArgumentException("Некорректный номер телефона: " + recipient);
        }
    }

    @Override
    public void sendNotification(String message, String recipient) {
        validateRecipient(recipient);
        log.info("[SMS] " + recipient + ": " + message);
    }
}
