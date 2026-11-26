package org.atv.club.model;

import lombok.Getter;
import lombok.ToString;
import org.atv.club.exception.GearExpiredException;
import org.atv.club.exception.PromoCodeExpiredException;
import org.atv.club.exception.InvalidATVException;

@Getter
@ToString(callSuper = true)
public class CorporateATV extends ATV {
    private final int activeLicensesCount;

    public CorporateATV(String name, String ownerName, double basePrice,
                        String tariff, int activeLicensesCount) {
        super(name, ownerName, basePrice, tariff);
        if (activeLicensesCount < 1) {
            throw new InvalidATVException("Количество квадроциклов должно быть не меньше 1");
        }
        this.activeLicensesCount = activeLicensesCount;
    }

    @Override
    public double calculateFinalPrice() throws GearExpiredException, PromoCodeExpiredException {
        // Список экипировки у компании всегда пуст, поэтому доплата равна нулю.
        return applyDiscount(getBasePrice() * getTariffCoefficient() * activeLicensesCount
                + calculateGearPrice());
    }

    @Override
    public void addGear(ProtectiveGear gear) {
        if (gear == null) {
            throw new IllegalArgumentException("Экипировка не может быть null");
        }
        throw new IllegalArgumentException("Корпоративным клиентам экипировка не выдаётся");
    }

}
