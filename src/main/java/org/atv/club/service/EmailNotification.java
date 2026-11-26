package org.atv.club.service;

import org.atv.club.exception.InvalidEmailException;

public class EmailNotification implements NotificationService {
    public static void validateEmail(String email) {
        if (email == null || !email.matches("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+")) {
            throw new InvalidEmailException("Некорректный email: " + email);
        }
    }

    @Override
    public void validateRecipient(String recipient) {
        validateEmail(recipient);
    }

    @Override
    public void sendNotification(String message, String recipient) {
        validateRecipient(recipient);
        System.out.println("[EMAIL] " + recipient + ": " + message);
    }
}
