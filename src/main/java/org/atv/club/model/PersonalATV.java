package org.atv.club.model;

import lombok.Builder;
import lombok.ToString;
import org.atv.club.exception.GearExpiredException;
import org.atv.club.exception.PromoCodeExpiredException;

@ToString(callSuper = true)
public class PersonalATV extends ATV {
    @Builder
    public PersonalATV(String name, String ownerName, double basePrice, String tariff) {
        super(name, ownerName, basePrice, tariff);
    }

    public PersonalATV(String name, String ownerName, double basePrice) {
        super(name, ownerName, basePrice);
    }

    @Override
    public double calculateFinalPrice() throws GearExpiredException, PromoCodeExpiredException {
        return applyDiscount(getBasePrice() * getTariffCoefficient() + calculateGearPrice());
    }
}
