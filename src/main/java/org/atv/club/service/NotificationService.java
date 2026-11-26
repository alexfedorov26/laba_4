package org.atv.club.service;

public interface NotificationService {
    void validateRecipient(String recipient);
    void sendNotification(String message, String recipient);
}
