package org.atv.club.repository;

import org.atv.club.billing.ATVClub;
import org.atv.club.model.*;
import org.atv.club.service.EmailNotification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.UUID;
import org.atv.club.exception.*;
import static org.junit.jupiter.api.Assertions.*;

class ATVRepositoryTest {
    @TempDir Path directory;

    @Test
    void saveAndLoadInMemory() throws Exception {
        // Arrange: отдельная тестовая база в оперативной памяти.
        ATVRepository repository = new ATVRepository(
                "jdbc:h2:mem:testdb_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        repository.initDatabase();
        ATV original = new PersonalATV("Polaris", "Иван", 3500, "Sport");
        original.setPhone("+79990000000");
        original.addGear(new ProtectiveGear("Шлем", 200, 2));
        original.addGear(new ProtectiveGear("Защита", 100, 2));
        original.setPromoCode(new PromoCode("SALE10", 10, LocalDate.now().plusDays(1)));
        double expected = original.calculateFinalPrice();

        // Act: сохраняем и читаем объект через новое JDBC-соединение.
        repository.save("ivan@example.com", original);
        ATV loaded = repository.findByEmail("ivan@example.com");

        // Assert: проверяем данные и итоговую стоимость.
        assertNotNull(loaded);
        assertEquals(expected, loaded.calculateFinalPrice(), 0.01);
        assertEquals(5265, loaded.calculateFinalPrice(), 0.01);
        assertEquals(2, loaded.getAppliedOptions().size());
        assertEquals("SALE10", loaded.getPromoCode().getCode());
        assertEquals("+79990000000", loaded.getPhone());
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void invalidDataIsNotSaved() throws Exception {
        ATVClub club = new ATVClub(new EmailNotification());
        ATV rental = new PersonalATV("Polaris", "Иван", 3500);
        rental.setPhone("bad-phone");
        assertThrows(IllegalArgumentException.class,
                () -> club.registerRental("ivan@example.com", rental));
        rental.setPhone("+79990000000");
        rental.setPromoCode(new PromoCode("OLD", 10, LocalDate.now().minusDays(1)));
        assertThrows(PromoCodeExpiredException.class,
                () -> club.registerRental("ivan@example.com", rental));
        assertEquals(0, club.getRentalCount());
    }

    @Test
    void storesDataAndPaymentBetweenConnections() throws Exception {
        String url = "jdbc:h2:" + directory.resolve("test_db").toAbsolutePath();
        ATVClub first = new ATVClub(new EmailNotification(), new ATVRepository(url));
        ATV rental = new PersonalATV("Polaris", "Иван", 3500, "Sport");
        rental.setPhone("+79990000000");
        rental.setBalance(10000);
        rental.addGear(new ProtectiveGear("Шлем", 200, 2));
        rental.addGear(new ProtectiveGear("Защита", 100, 2));
        rental.setPromoCode(new PromoCode("SALE10", 10, LocalDate.now().plusDays(1)));
        first.registerRental("ivan@example.com", rental);
        assertEquals(5265, first.processPaymentByEmail("ivan@example.com"), 0.01);

        ATVClub second = new ATVClub(new EmailNotification(), new ATVRepository(url));
        ATV saved = second.findRental("ivan@example.com");
        assertEquals("+79990000000", saved.getPhone());
        assertEquals(2, saved.getAppliedOptions().size());
        assertEquals("SALE10", saved.getPromoCode().getCode());
        assertTrue(saved.isPaid());
        assertEquals(4735, saved.getBalance(), 0.01);
        assertThrows(IllegalStateException.class, () -> second.processPaymentByEmail("ivan@example.com"));
    }
}
