package org.atv.club.billing;

import lombok.RequiredArgsConstructor;
import org.atv.club.exception.*;
import org.atv.club.model.ATV;
import org.atv.club.service.EmailNotification;
import org.atv.club.service.NotificationService;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

@RequiredArgsConstructor
public class ATVClub {
    private static final List<Double> paidOrders = new ArrayList<>();
    private final NotificationService notificationService;
    private final Map<String, ATV> database = new HashMap<>();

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
            throws ATVNotFoundException, GearExpiredException, PromoCodeExpiredException, InsufficientFundsException {
        processPaymentByEmail(email, email);
    }

    // Для SMS вторым аргументом передаётся номер телефона.
    public void processPaymentByEmail(String email, String contact)
            throws ATVNotFoundException, GearExpiredException, PromoCodeExpiredException, InsufficientFundsException {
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
        paidOrders.add(finalPrice);
        String message = String.format("Оплата аренды %s (%s): %.2f руб. Остаток: %.2f руб.",
                atv.getName(), atv.getTariff(), finalPrice, atv.getBalance());
        notificationService.sendNotification(message, contact);
    }

    public boolean hasRental(String email) {
        return database.containsKey(email);
    }

    public int getRentalCount() {
        return database.size();
    }

    // Stream не принимает методы с checked exceptions напрямую.
    // Сохраняем исходную ошибку, а не подставляем нулевую цену.
    private double priceForAnalytics(ATV atv) {
        try {
            return atv.calculateFinalPrice();
        } catch (GearExpiredException | PromoCodeExpiredException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    public List<ATV> findVipClients(double minPrice) {
        return database.values().stream()
                .filter(atv -> priceForAnalytics(atv) > minPrice)
                .toList();
    }

    // Потенциальная выручка от всех зарегистрированных аренд.
    public double calculateTotalRevenue() {
        return database.values().stream()
                .mapToDouble(this::priceForAnalytics)
                .sum();
    }

    public long countByTariff(String tariff) {
        return database.values().stream()
                .filter(atv -> atv.getTariff().equals(tariff))
                .count();
    }

    // Реальная выручка: только успешно проведённые платежи.
    public static int getTotalOrdersCount() {
        return paidOrders.size();
    }

    public static double getTotalRevenue() {
        return paidOrders.stream().mapToDouble(Double::doubleValue).sum();
    }

    public static void printGlobalStats() {
        System.out.println("\nСтатистика ATVClub");
        System.out.println("Оплаченных заказов: " + getTotalOrdersCount());
        System.out.printf("Фактическая выручка: %.2f руб.%n", getTotalRevenue());
    }
}
