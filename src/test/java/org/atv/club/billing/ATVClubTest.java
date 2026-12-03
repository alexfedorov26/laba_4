package org.atv.club.billing;

import org.atv.club.Main;
import org.atv.club.exception.*;
import org.atv.club.model.*;
import org.atv.club.service.EmailNotification;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ATVClubTest {
    private void register(ATVClub club, String email, ATV atv) throws Exception {
        atv.setPhone("+79990000000");
        club.registerRental(email, atv);
    }

    @Test
    void calculatesPriceWithGearAndPromo() throws Exception {
        // Arrange
        ATV atv = new PersonalATV("Polaris", "Иван", 3500, "Sport");
        atv.addGear(new ProtectiveGear("Шлем", 200, 2));
        atv.addGear(new ProtectiveGear("Защита", 100, 2));
        atv.setPromoCode(new PromoCode("SALE10", 10, LocalDate.now().plusDays(1)));
        // Act
        double price = atv.calculateFinalPrice();
        // Assert: (3500 * 1.5 + 400 + 200) * 0.9 = 5265
        assertEquals(5265, price, 0.01);
    }

    @Test
    void rejectsNegativePrice() {
        // Arrange
        double price = -500;
        // Act + Assert
        assertThrows(InvalidATVException.class, () -> new PersonalATV("Polaris", "Иван", price));
    }

    @Test
    void rejectsUnknownEmail() {
        // Arrange
        ATVClub club = new ATVClub(new EmailNotification());
        // Act + Assert
        assertThrows(ATVNotFoundException.class, () -> club.processPaymentByEmail("fake@example.com"));
    }

    @Test
    void findsOnlyVipClients() throws Exception {
        // Arrange
        ATVClub club = new ATVClub(new EmailNotification());
        ATV cheap = new PersonalATV("Polaris", "Иван", 3000);
        ATV boundary = new PersonalATV("Polaris", "Анна", 5000);
        ATV expensive = new PersonalATV("Yamaha", "Пётр", 6000);
        register(club, "ivan@example.com", cheap);
        register(club, "anna@example.com", boundary);
        register(club, "petr@example.com", expensive);
        // Act
        List<ATV> vip = club.findVipClients(5000);
        // Assert
        assertEquals(1, vip.size());
        assertEquals("petr@example.com", vip.get(0).getEmail());
    }

    @Test
    void calculatesTotalRevenue() throws Exception {
        // Arrange
        ATVClub club = new ATVClub(new EmailNotification());
        register(club, "a@example.com", new PersonalATV("Polaris", "Иван", 3000));
        register(club, "b@example.com", new PersonalATV("Yamaha", "Анна", 4000, "Sport"));
        // Act
        double revenue = club.calculateTotalRevenue();
        // Assert
        assertEquals(9000, revenue, 0.01);
    }

    @Test
    void countsTariff() throws Exception {
        // Arrange
        ATVClub club = new ATVClub(new EmailNotification());
        register(club, "a@example.com", new PersonalATV("Polaris", "Иван", 3000, "Sport"));
        register(club, "b@example.com", new PersonalATV("Yamaha", "Анна", 4000));
        register(club, "c@example.com", new CorporateATV("Can-Am", "Компания", 5000, "Sport", 2));
        // Act
        long count = club.countByTariff("Sport");
        // Assert
        assertEquals(2, count);
    }

    @Test
    void rejectsDuplicateEmail() throws Exception {
        // Arrange
        ATVClub club = new ATVClub(new EmailNotification());
        ATV atv = new PersonalATV("Polaris", "Иван", 3000);
        register(club, "a@example.com", atv);
        // Act + Assert
        assertThrows(DuplicateATVException.class, () -> register(club, "a@example.com", atv));
        assertEquals(1, club.getRentalCount());
    }

    @Test
    void rejectsExpiredPromo() {
        // Arrange
        ATV atv = new PersonalATV("Polaris", "Иван", 3000);
        atv.setPromoCode(new PromoCode("OLD", 10, LocalDate.now().minusDays(1)));
        // Act + Assert
        assertThrows(PromoCodeExpiredException.class, atv::calculateFinalPrice);
    }

    @Test
    void rejectsExpiredGear() {
        // Arrange
        ATV atv = new PersonalATV("Polaris", "Иван", 3000);
        atv.addGear(new ProtectiveGear("Шлем", 200, 1, LocalDate.now().minusDays(1)));
        // Act + Assert
        assertThrows(GearExpiredException.class, atv::calculateFinalPrice);
    }

    @Test
    void rejectsInsufficientFunds() throws Exception {
        // Arrange
        ATVClub club = new ATVClub(new EmailNotification());
        ATV atv = new PersonalATV("Polaris", "Иван", 3000);
        atv.setBalance(1000);
        register(club, "a@example.com", atv);
        // Act + Assert
        assertThrows(InsufficientFundsException.class, () -> club.processPaymentByEmail("a@example.com"));
        assertEquals(1000, club.findRental("a@example.com").getBalance(), 0.01);
    }

    @Test
    void paymentReducesBalance() throws Exception {
        // Arrange
        ATVClub club = new ATVClub(new EmailNotification());
        ATV atv = new PersonalATV("Polaris", "Иван", 3000);
        atv.setBalance(5000);
        register(club, "a@example.com", atv);
        // Act
        club.processPaymentByEmail("a@example.com");
        // Assert
        assertEquals(2000, club.findRental("a@example.com").getBalance(), 0.01);
        assertTrue(club.findRental("a@example.com").isPaid());
    }

    @Test
    void corporateRentalCannotAddGear() {
        // Arrange
        ATV atv = new CorporateATV("Can-Am", "Компания", 4000, "Sport", 2);
        ProtectiveGear gear = new ProtectiveGear("Шлем", 200);
        // Act + Assert
        assertThrows(IllegalArgumentException.class, () -> atv.addGear(gear));
    }

    @Test
    void generates50UniqueClients() throws Exception {
        // Arrange
        ATVClub club = new ATVClub(new EmailNotification());
        // Act
        Main.generateClients(club, 50);
        // Assert
        assertEquals(50, club.getRentalCount());
        assertEquals(50, club.countByTariff("Standard") + club.countByTariff("Sport")
                + club.countByTariff("Monster-Track"));
    }

    @Test
    void rejectsInvalidEmail() {
        // Arrange
        ATVClub club = new ATVClub(new EmailNotification());
        ATV atv = new PersonalATV("Polaris", "Иван", 3000);
        // Act + Assert
        assertThrows(InvalidEmailException.class, () -> register(club, "bad-email", atv));
    }

    @Test
    void rejectsInvalidGearAndPromo() {
        // Arrange
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        // Act + Assert
        assertThrows(InvalidGearException.class, () -> new ProtectiveGear("Шлем", -200));
        assertThrows(InvalidPromoCodeException.class, () -> new PromoCode("BAD CODE", 150, tomorrow));
    }
}
