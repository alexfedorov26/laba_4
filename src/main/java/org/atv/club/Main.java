package org.atv.club;

import org.atv.club.billing.ATVClub;
import org.atv.club.exception.*;
import org.atv.club.model.*;
import org.atv.club.repository.ATVRepository;
import org.atv.club.service.EmailNotification;
import org.atv.club.service.SmsNotification;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class Main {
    public static void generateClients(ATVClub club, int count)
            throws DuplicateATVException, GearExpiredException, PromoCodeExpiredException {
        club.generateClients(count);
    }

    public static void main(String[] args) {
        try {
            Files.createDirectories(Path.of("data"));
            ATVRepository repository = new ATVRepository("jdbc:h2:./data/atvclub_db");
            ATVClub club = new ATVClub(new EmailNotification(), repository);

            // При повторном запуске данные уже есть в файле H2.
            if (club.getRentalCount() == 0) {
                generateClients(club, 30); // Для защиты можно закомментировать эту строку.
                System.out.println("Сгенерировано 30 клиентов.");
                demonstrateNotifications(club, repository);
            } else {
                System.out.println("Клиенты загружены из существующей базы H2.");
            }

            System.out.println("Всего клиентов: " + club.getRentalCount());
            System.out.printf("Прогнозируемая выручка: %.2f руб.%n", club.calculateTotalRevenue());
            List<ATV> vip = club.findVipClients(10000);
            System.out.println("VIP-клиентов: " + vip.size());
            for (ATV atv : vip) {
                System.out.printf("%s | %s | %s | %.2f руб.%n", atv.getEmail(),
                        atv.getOwnerName(), atv.getTariff(), atv.calculateFinalPrice());
            }
            System.out.println("Standard: " + club.countByTariff("Standard"));
            System.out.println("Sport: " + club.countByTariff("Sport"));
            System.out.println("Monster-Track: " + club.countByTariff("Monster-Track"));
            demonstrateErrors(club);
        } catch (Exception e) {
            System.out.println("Ошибка: " + e.getMessage());
        } finally {
            System.out.println("Работа программы завершена.");
        }
    }

    private static void demonstrateNotifications(ATVClub club, ATVRepository repository) throws Exception {
        List<ATV> clients = club.getAllRentals();
        if (clients.size() >= 2) {
            ATV first = clients.get(0);
            club.processPaymentByEmail(first.getEmail());
            ATV second = clients.get(1);
            ATVClub smsClub = new ATVClub(new SmsNotification(), repository);
            smsClub.processPaymentByEmail(second.getEmail(), second.getPhone());
        }
    }

    private static void demonstrateErrors(ATVClub club) {
        System.out.println("\nПроверка исключений:");
        try {
            new PersonalATV("Polaris", "Иван", -100);
        } catch (InvalidATVException e) {
            System.out.println(e.getMessage());
        }
        try {
            club.processPaymentByEmail("missing@example.invalid");
        } catch (Exception e) {
            System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        ATV rental = new PersonalATV("Polaris", "Иван", 3500);
        rental.setPhone("+79990000000");
        try {
            club.registerRental("wrong-email", rental);
        } catch (Exception e) {
            System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        try {
            List<ATV> clients = club.getAllRentals();
            if (!clients.isEmpty()) club.registerRental(clients.get(0).getEmail(), rental);
        } catch (Exception e) {
            System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        rental.setPromoCode(new PromoCode("OLD", 10, LocalDate.now().minusDays(1)));
        try {
            club.registerRental("expired@example.invalid", rental);
        } catch (Exception e) {
            System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        System.out.println("После проверок клиентов: " + club.getRentalCount());
    }
}
