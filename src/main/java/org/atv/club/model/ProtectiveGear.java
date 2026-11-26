package org.atv.club.model;

import org.atv.club.exception.GearExpiredException;
import org.atv.club.exception.InvalidGearException;
import java.time.LocalDate;

public class ProtectiveGear {
    private final String name;
    private double price;
    private final int hours;
    private final LocalDate expirationDate;

    public ProtectiveGear(String name, double price, int hours, LocalDate expirationDate) {
        if (name == null || name.isBlank() || hours < 1 || expirationDate == null) {
            throw new InvalidGearException("Некорректные данные экипировки");
        }
        this.name = name;
        setPrice(price);
        this.hours = hours;
        this.expirationDate = expirationDate;
    }

    public ProtectiveGear(String name, double price, int hours) {
        this(name, price, hours, LocalDate.now().plusYears(1));
    }

    public ProtectiveGear(String name, double price) {
        this(name, price, 1);
    }

    public void checkExpiration() throws GearExpiredException {
        if (expirationDate.isBefore(LocalDate.now())) {
            throw new GearExpiredException("Истёк срок допуска экипировки: " + name);
        }
    }

    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getHours() { return hours; }

    public void setPrice(double price) {
        if (!Double.isFinite(price) || price < 0) {
            throw new InvalidGearException("Цена экипировки не может быть отрицательной или некорректной");
        }
        this.price = price;
    }
}
