package org.atv.club.model;

import org.atv.club.exception.GearExpiredException;

public class PersonalATV extends ATV {
    public PersonalATV(String name, String ownerName, double basePrice, String tariff) {
        super(name, ownerName, basePrice, tariff);
    }

    public PersonalATV(String name, String ownerName, double basePrice) {
        super(name, ownerName, basePrice);
    }

    @Override
    public double calculateFinalPrice() throws GearExpiredException {
        return getBasePrice() * getTariffCoefficient() + calculateGearPrice();
    }
}
