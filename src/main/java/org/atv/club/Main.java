package org.atv.club;

import net.datafaker.Faker;
import org.atv.club.billing.ATVClub;
import org.atv.club.exception.*;
import org.atv.club.model.*;
import org.atv.club.service.EmailNotification;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class Main {
    public static void generateClients(ATVClub club, int count) throws DuplicateATVException {
        Faker faker = new Faker(Locale.ENGLISH);
        Random random = new Random();
        String[] tariffs = {"Standard", "Sport", "Monster-Track"};
        String[] models = {"Polaris Sportsman", "Yamaha Grizzly", "Can-Am Outlander"};

        for (int i = 0; i < count; i++) {
            String owner = faker.name().fullName();
            String email = faker.internet().emailAddress();
            while (club.hasRental(email)) {
                email = faker.internet().emailAddress();
            }
            String model = models[random.nextInt(models.length)];
            String tariff = tariffs[random.nextInt(tariffs.length)];
            double price = 2000 + random.nextInt(5001);
            ATV atv;

            if (random.nextInt(4) == 0) {
                atv = new CorporateATV(model, owner, price, tariff, 1 + random.nextInt(5));
            } else {
                // Builder вызывает обычный конструктор с проверками.
                atv = PersonalATV.builder()
                        .name(model)
                        .ownerName(owner)
                        .basePrice(price)
                        .tariff(tariff)
                        .build();
                int hours = 1 + random.nextInt(3);
                atv.addGear(new ProtectiveGear("Шлем", 200, hours));
                if (random.nextBoolean()) {
                    atv.addGear(new ProtectiveGear("Защита", 100, hours));
                }
                if (random.nextBoolean()) {
                    atv.addGear(new ProtectiveGear("Перчатки", 150, hours));
                }
            }
            if (random.nextBoolean()) {
                atv.setPromoCode(new PromoCode("SALE10", 10, LocalDate.now().plusDays(30)));
            }
            atv.setBalance(100000);
            club.registerRental(email, atv);
        }
    }

    public static void main(String[] args) {
        ATVClub club = new ATVClub(new EmailNotification());
        try {
            generateClients(club, 50);
            System.out.println("Зарегистрировано клиентов: " + club.getRentalCount());

            double minPrice = 10000;
            List<ATV> vipClients = club.findVipClients(minPrice);
            System.out.println("\nVIP-клиенты (чек больше " + minPrice + " руб.): " + vipClients.size());
            for (ATV atv : vipClients) {
                System.out.printf("%s — %s — %.2f руб.%n",
                        atv.getOwnerName(), atv.getTariff(), atv.calculateFinalPrice());
            }
            System.out.printf("%nПотенциальная выручка по всей базе: %.2f руб.%n",
                    club.calculateTotalRevenue());
            System.out.println("Standard: " + club.countByTariff("Standard"));
            System.out.println("Sport: " + club.countByTariff("Sport"));
            System.out.println("Monster-Track: " + club.countByTariff("Monster-Track"));
        } catch (DuplicateATVException | GearExpiredException | PromoCodeExpiredException
                 | IllegalStateException e) {
            System.out.println("Ошибка: " + e.getMessage());
        } finally {
            System.out.println("\nРабота программы завершена.");
        }
    }
}
