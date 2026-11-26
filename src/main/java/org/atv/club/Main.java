package org.atv.club;

import org.atv.club.billing.ATVClub;
import org.atv.club.exception.*;
import org.atv.club.model.*;
import org.atv.club.service.EmailNotification;
import org.atv.club.service.SmsNotification;
import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        ATVClub club = new ATVClub(new EmailNotification());
        ATV personal = new PersonalATV("Polaris Sportsman", "Иван", 3500, "Sport");
        personal.setBalance(10000);
        personal.addGear(new ProtectiveGear("Шлем", 200, 2));
        personal.addGear(new ProtectiveGear("Защита", 100, 2));

        ATV second = new PersonalATV("Yamaha Grizzly", "Пётр", 3000);
        second.setBalance(5000);
        second.addGear(new ProtectiveGear("Шлем", 200));
        second.addGear(new ProtectiveGear("Перчатки", 100));

        ATV corporate = new CorporateATV("Can-Am Outlander", "Компания", 4000, "Monster-Track", 5);
        corporate.setBalance(50000);

        System.out.println("1. Успешная регистрация и оплата");
        try {
            club.registerRental("ivan@mail.ru", personal);
            club.registerRental("petr@mail.ru", second);
            club.registerRental("company@mail.ru", corporate);
            club.processPaymentByEmail("ivan@mail.ru");
            club.processPaymentByEmail("petr@mail.ru");
            club.processPaymentByEmail("company@mail.ru");
        } catch (DuplicateATVException | ATVNotFoundException | GearExpiredException | InsufficientFundsException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("\n2. Несуществующая аренда");
        try {
            club.processPaymentByEmail("fake@mail.com");
        } catch (ATVNotFoundException | GearExpiredException | InsufficientFundsException e) {
            System.out.println("Ошибка: " + e.getMessage());
        } finally {
            System.out.println("Попытка оплаты завершена");
        }

        System.out.println("\n3. Отрицательная цена");
        try {
            new PersonalATV("Honda Rancher", "Олег", -500);
        } catch (InvalidATVException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("\n4. Повторная регистрация");
        try {
            club.registerRental("ivan@mail.ru", second);
        } catch (DuplicateATVException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("\n5. Просроченная экипировка");
        ATV expired = new PersonalATV("Honda Rancher", "Олег", 2000);
        expired.setBalance(5000);
        expired.addGear(new ProtectiveGear("Старый шлем", 200, 1, LocalDate.now().minusDays(1)));
        try {
            club.registerRental("oleg@mail.ru", expired);
            club.processPaymentByEmail("oleg@mail.ru");
        } catch (DuplicateATVException | ATVNotFoundException | GearExpiredException | InsufficientFundsException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("\n6. Недостаточно средств");
        // После первой оплаты у Петра осталось 1700 руб., а аренда стоит 3300 руб.
        try {
            club.processPaymentByEmail("petr@mail.ru");
        } catch (ATVNotFoundException | GearExpiredException | InsufficientFundsException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("\n7. Некорректная экипировка");
        try {
            new ProtectiveGear("Шлем", -200);
        } catch (InvalidGearException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("\n8. Некорректный email");
        try {
            club.registerRental("wrong-email", personal);
        } catch (InvalidEmailException | DuplicateATVException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("\n9. Экипировка null");
        try {
            personal.addGear(null);
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("\n10. Экипировка для компании");
        try {
            corporate.addGear(new ProtectiveGear("Шлем", 200));
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("\n11. Уведомление по SMS");
        ATVClub smsClub = new ATVClub(new SmsNotification());
        ATV smsRental = new PersonalATV("Stels Guepard", "Анна", 2000);
        smsRental.setBalance(3000);
        smsRental.addGear(new ProtectiveGear("Шлем", 200));
        smsRental.addGear(new ProtectiveGear("Защита", 100));
        try {
            smsClub.registerRental("anna@mail.ru", smsRental);
            smsClub.processPaymentByEmail("anna@mail.ru", "+79161234567");
        } catch (DuplicateATVException | ATVNotFoundException | GearExpiredException | InsufficientFundsException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        ATVClub.printGlobalStats();
        System.out.println("Программа завершилась без аварий.");
    }
}
