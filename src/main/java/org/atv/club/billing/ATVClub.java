package org.atv.club.billing;

import org.atv.club.exception.*;
import org.atv.club.model.ATV;
import org.atv.club.service.EmailNotification;
import org.atv.club.service.NotificationService;
import java.util.HashMap;
import java.util.Map;

public class ATVClub {
    private static int totalOrdersCount = 0;
    private static double totalRevenue = 0;
    private final NotificationService notificationService;
    private final Map<String, ATV> database = new HashMap<>();

    public ATVClub(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    public void registerRental(String email, ATV atv) throws DuplicateATVException {
        EmailNotification.validateEmail(email);
        if (atv == null) {
            throw new IllegalArgumentException("Аренда не может быть null");
        }
        if (database.containsKey(email)) {
            throw new DuplicateATVException("Email уже зарегистрирован: " + email);
        }
        database.put(email, atv);
    }

    public void processPaymentByEmail(String email)
            throws ATVNotFoundException, GearExpiredException, InsufficientFundsException {
        processPaymentByEmail(email, email);
    }

    // Для SMS вторым аргументом передаётся номер телефона.
    public void processPaymentByEmail(String email, String contact)
            throws ATVNotFoundException, GearExpiredException, InsufficientFundsException {
        ATV atv = database.get(email);
        if (atv == null) {
            throw new ATVNotFoundException("Аренда не найдена: " + email);
        }
        double finalPrice = Math.round(atv.calculateFinalPrice() * 100) / 100.0;
        if (atv.getBalance() < finalPrice) {
            throw new InsufficientFundsException("Недостаточно средств у клиента " + atv.getOwnerName());
        }
        notificationService.validateRecipient(contact);
        atv.setBalance(Math.round((atv.getBalance() - finalPrice) * 100) / 100.0);
        totalOrdersCount++;
        totalRevenue += finalPrice;
        String message = String.format("Оплата аренды %s (%s): %.2f руб. Остаток: %.2f руб.",
                atv.getName(), atv.getTariff(), finalPrice, atv.getBalance());
        notificationService.sendNotification(message, contact);
    }

    public static int getTotalOrdersCount() { return totalOrdersCount; }
    public static double getTotalRevenue() { return totalRevenue; }

    public static void printGlobalStats() {
        System.out.println("\nСтатистика ATVClub");
        System.out.println("Всего заказов: " + totalOrdersCount);
        System.out.printf("Общая выручка: %.2f руб.%n", totalRevenue);
    }
}
