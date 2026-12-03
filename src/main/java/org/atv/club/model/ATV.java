package org.atv.club.model;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.atv.club.exception.GearExpiredException;
import org.atv.club.exception.PromoCodeExpiredException;
import org.atv.club.exception.InvalidATVException;
import java.util.ArrayList;
import java.util.List;

@Getter
@ToString
public abstract class ATV {
    private static final double STANDARD_COEF = 1.0;
    private static final double SPORT_COEF = 1.5;
    private static final double MONSTER_TRACK_COEF = 2.1;

    private final String name;
    private final String ownerName;
    private final double basePrice;
    private final String tariff;
    private double balance;
    @Setter
    private String email;
    @Setter
    private String phone = "";
    @Setter
    private boolean paid;
    @Getter(lombok.AccessLevel.NONE)
    private final List<ProtectiveGear> appliedOptions = new ArrayList<>();

    @Setter
    private PromoCode promoCode;

    public ATV(String name, String ownerName, double basePrice, String tariff) {
        if (name == null || name.isBlank() || ownerName == null || ownerName.isBlank()) {
            throw new InvalidATVException("Название квадроцикла и имя клиента обязательны");
        }
        if (!Double.isFinite(basePrice) || basePrice <= 0) {
            throw new InvalidATVException("Базовая цена должна быть больше нуля");
        }
        if (!"Standard".equals(tariff) && !"Sport".equals(tariff)
                && !"Monster-Track".equals(tariff)) {
            throw new InvalidATVException("Неизвестный тариф: " + tariff);
        }
        this.name = name;
        this.ownerName = ownerName;
        this.basePrice = basePrice;
        this.tariff = tariff;
    }

    public ATV(String name, String ownerName, double basePrice) {
        this(name, ownerName, basePrice, "Standard");
    }

    public abstract double calculateFinalPrice() throws GearExpiredException, PromoCodeExpiredException;

    protected double applyDiscount(double price) throws PromoCodeExpiredException {
        if (promoCode != null) {
            promoCode.checkExpiration();
            price = price * (1 - promoCode.getDiscount() / 100.0);
        }
        return Math.round(price * 100) / 100.0;
    }

    public List<ProtectiveGear> getAppliedOptions() {
        return List.copyOf(appliedOptions);
    }

    public void addGear(ProtectiveGear gear) {
        if (gear == null) {
            throw new IllegalArgumentException("Экипировка не может быть null");
        }
        appliedOptions.add(gear);
    }

    // Общий расчёт стоимости всей экипировки.
    protected double calculateGearPrice() throws GearExpiredException {
        double price = 0;
        for (ProtectiveGear gear : appliedOptions) {
            gear.checkExpiration();
            price += gear.getPrice() * gear.getHours();
        }
        return price;
    }

    protected double getTariffCoefficient() {
        if (tariff.equals("Sport")) {
            return SPORT_COEF;
        }
        if (tariff.equals("Monster-Track")) {
            return MONSTER_TRACK_COEF;
        }
        return STANDARD_COEF;
    }

    public void setBalance(double balance) {
        if (!Double.isFinite(balance) || balance < 0) {
            throw new IllegalArgumentException("Баланс не может быть отрицательным или некорректным");
        }
        this.balance = balance;
    }
}
