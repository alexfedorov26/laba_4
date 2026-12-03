package org.atv.club.billing;

import org.atv.club.exception.*;
import org.atv.club.model.*;
import net.datafaker.Faker;
import java.time.LocalDate;
import java.util.Random;
import org.atv.club.repository.ATVRepository;
import org.atv.club.service.EmailNotification;
import org.atv.club.service.NotificationService;
import org.atv.club.service.SmsNotification;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ATVClub {
    private final NotificationService notificationService;
    private final ATVRepository repository;

    public ATVClub(NotificationService notificationService, ATVRepository repository) {
        this.notificationService = notificationService;
        this.repository = repository;
        repository.initDatabase();
    }

    // Отдельная база в памяти для тестов.
    public ATVClub(NotificationService notificationService) {
        this(notificationService, new ATVRepository("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"));
    }

    public void registerRental(String email, ATV atv) throws DuplicateATVException, GearExpiredException, PromoCodeExpiredException {
        EmailNotification.validateEmail(email);
        if (atv == null) throw new IllegalArgumentException("Аренда не может быть null");
        email = email.toLowerCase(Locale.ROOT);
        // Проверяем все данные до записи в БД.
        new SmsNotification().validateRecipient(atv.getPhone());
        atv.calculateFinalPrice();
        repository.save(email, atv);
        atv.setEmail(email);
    }

    public double processPaymentByEmail(String email)
            throws ATVNotFoundException, GearExpiredException, PromoCodeExpiredException, InsufficientFundsException {
        return processPaymentByEmail(email, email);
    }

    public double processPaymentByEmail(String email, String contact)
            throws ATVNotFoundException, GearExpiredException, PromoCodeExpiredException, InsufficientFundsException {
        email = email.toLowerCase(Locale.ROOT);
        ATV atv = repository.findByEmail(email);
        if (atv == null) throw new ATVNotFoundException("Аренда не найдена: " + email);
        if (atv.isPaid()) throw new IllegalStateException("Аренда уже оплачена");
        double price = atv.calculateFinalPrice();
        if (atv.getBalance() < price) {
            throw new InsufficientFundsException("Недостаточно средств у клиента " + atv.getOwnerName());
        }
        notificationService.validateRecipient(contact);
        if (!repository.markPaid(email, price)) {
            throw new IllegalStateException("Не удалось провести оплату: данные изменились. Обновите таблицу.");
        }
        notificationService.sendNotification(String.format("Оплата аренды %s: %.2f руб.", atv.getName(), price), contact);
        return price;
    }

    public List<ATV> getAllRentals() {
        return repository.findAll();
    }

    public ATV findRental(String email) {
        return repository.findByEmail(email.toLowerCase(Locale.ROOT));
    }

    public boolean hasRental(String email) {
        return findRental(email) != null;
    }

    public int getRentalCount() {
        return getAllRentals().size();
    }

    public double priceForAnalytics(ATV atv) {
        try {
            return atv.calculateFinalPrice();
        } catch (GearExpiredException | PromoCodeExpiredException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    public List<ATV> findVipClients(double minPrice) {
        return getAllRentals().stream()
                .filter(atv -> priceForAnalytics(atv) > minPrice)
                .toList();
    }

    public double calculateTotalRevenue() {
        return getAllRentals().stream()
                .mapToDouble(this::priceForAnalytics)
                .sum();
    }

    public long countByTariff(String tariff) {
        return getAllRentals().stream()
                .filter(atv -> atv.getTariff().equals(tariff))
                .count();
    }

    public void generateClients(int count) throws DuplicateATVException, GearExpiredException, PromoCodeExpiredException {
        Faker faker = new Faker(Locale.ENGLISH);
        Random random = new Random();
        String[] tariffs = {"Standard", "Sport", "Monster-Track"};
        String[] models = {"Polaris Sportsman", "Yamaha Grizzly", "Can-Am Outlander"};

        for (int i = 0; i < count; i++) {
            String owner = faker.name().fullName();
            String email = faker.internet().emailAddress();
            while (hasRental(email) || !email.matches("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+")) {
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
            atv.setPhone(String.format("+7999%07d", random.nextInt(10000000)));
            atv.setBalance(100000);
            registerRental(email, atv);
        }
    }
}
